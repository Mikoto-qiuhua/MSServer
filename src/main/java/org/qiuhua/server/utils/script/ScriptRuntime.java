package org.qiuhua.server.utils.script;

import lombok.Getter;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;

/**
 * 某个脚本作用域对应的运行时。
 *
 * <p>运行时根据 {@link ScriptLoader} 已解析的入口创建执行环境：每个 {@link ScriptFile} 在本运行时中拥有独立的
 * GraalVM {@link Context}，同一文件的入口共享顶层变量，不同文件的 Context 相互隔离。不同运行时也会分别创建
 * Context，因此可以复用同一个加载器而不共享 JavaScript 状态。</p>
 *
 * <p>通过 {@link #dispatch(ScriptType, Predicate, Object...)} 同步触发入口。同一个 Context 使用公平锁串行访问，
 * 不同 Context 不共享锁。运行时所有者应在作用域结束时调用 {@link #close()}。</p>
 */
public class ScriptRuntime{


    /** 当前运行时所属的业务对象，可通过 getter 查询；不会自动作为 JavaScript 绑定注入。 */
    @Getter
    private final Object owner;

    /** 当前运行时中每个脚本文件对应的执行状态，包含该文件独有的 Context。 */
    private final LinkedHashMap<ScriptFile, ScriptContext> scripts = new LinkedHashMap<>();

    /** 按脚本类型预先建立的入口索引，dispatch 无需再扫描所有脚本文件。 */
    private final EnumMap<ScriptType, List<RuntimeFunction>> runtimeFunctions = new EnumMap<>(ScriptType.class);

    /** 运行时关闭标记，用于拒绝关闭开始后的新分发请求，并保证关闭流程只启动一次。 */
    private final AtomicBoolean closed = new AtomicBoolean();

    /**
     * 从已加载的脚本定义创建当前作用域的运行时。
     *
     * <p>每个脚本文件创建一个 Context，并在其中执行一次顶层代码；之后该文件的入口函数都复用这个 Context。</p>
     *
     * @param scriptLoader 已扫描并解析脚本文件及入口的加载器
     * @param owner 当前运行时所属的业务对象
     * @param bindings 注入到每个脚本 Context 的 JavaScript 全局绑定
     */
    public ScriptRuntime(ScriptLoader scriptLoader, Object owner, Map<String, Object> bindings) {
        this.owner = owner;

        // 一个文件只创建一个 Context，使其顶层变量在该文件的不同入口之间保持共享。
        for(ScriptFile scriptFile : scriptLoader.getScriptFileList()){
            ScriptContext scriptContext = new ScriptContext(JavaScript.createContext(bindings));
            scriptContext.context.eval(scriptFile.getSource());
            scripts.put(scriptFile, scriptContext);
        }
        // 将入口函数解析为与其所属 Context 绑定的 Value，运行时分发时可直接调用。
        for(ScriptLoader.ScriptFunctionEntry entry : scriptLoader.getAllFunctionEntries()){
            ScriptContext scriptContext = scripts.get(entry.scriptFile());
            Value value = scriptContext.context.getBindings("js").getMember(entry.function().functionName());
            if(value == null || !value.canExecute()){
                MSLogger.error("JS文件 {} 中不存在可执行入口: {}", entry.scriptFile().getScriptPath(), entry.function().functionName());
                continue;
            }
            runtimeFunctions
                    .computeIfAbsent(entry.function().type(), key -> new ArrayList<>())
                    .add(new RuntimeFunction(entry.function(), value, scriptContext));

        }
    }


    /**
     * 在当前线程同步分发指定类型的入口。
     *
     * <p>按照加载器提供的顺序检查该类型的入口，并执行所有通过 {@code filter} 的函数。每个函数收到相同的参数；
     * 执行期间仅持有所属 Context 的公平锁，因此同一 Context 不会被并发访问，而不同 Context 仍可并行执行。
     * 单个函数抛出的异常会记录日志，之后仍会继续处理其他入口。运行时关闭后，本方法不再启动新的执行。</p>
     *
     * @param scriptType 要分发的脚本事件类型
     * @param filter 入口筛选条件，返回 {@code true} 时执行对应函数
     * @param arguments 传递给每个 JavaScript 入口的参数
     */
    public void dispatch(ScriptType scriptType, Predicate<ScriptFile.ScriptFunction> filter, Object... arguments){
        if (closed.get()) return;
        for(RuntimeFunction runtimeFunction : runtimeFunctions.getOrDefault(scriptType, List.of())){
            if (closed.get()) return;
            if (!filter.test(runtimeFunction.definition())) {
                continue;
            }
            ScriptContext scriptContext = runtimeFunction.scriptContext();
            scriptContext.lock.lock();
            try {
                if (closed.get() || scriptContext.closed) return;
                runtimeFunction.value().execute(arguments);
            } catch (Exception exception) {
                MSLogger.error("脚本 {} 函数 {} 执行失败", exception, runtimeFunction.definition().functionName());
            } finally {
                try {
                    scriptContext.finishExecution();
                } catch (Exception exception) {
                    MSLogger.error("脚本 {} 结束后关闭 Context 失败", exception, runtimeFunction.definition().functionName());
                } finally {
                    scriptContext.lock.unlock();
                }
            }
        }
    }



    /** 保存解析后的入口定义、GraalVM 函数值及其所属 Context 状态。 */
    private record RuntimeFunction(ScriptFile.ScriptFunction definition, Value value, ScriptContext scriptContext) {
    }

    /** 单个脚本文件在当前运行时中的 Context、访问锁和关闭状态。 */
    private static final class ScriptContext {
        /** 该文件独有的 JavaScript Context；访问和关闭均须受 {@link #lock} 保护。 */
        private final Context context;

        /** 串行化同一 Context 的执行与关闭；公平策略按等待顺序让线程获取访问权。 */
        private final ReentrantLock lock = new ReentrantLock(true);

        /** Context 的逻辑关闭状态，只能在持有 {@link #lock} 时访问。 */
        private boolean closed;

        /** 关闭请求来自当前入口执行期间时，延迟到入口返回后再关闭底层 Context。 */
        private boolean closePending;

        /**
         * 包装一个新建的脚本 Context。
         *
         * @param context 当前脚本文件使用的 GraalVM Context
         */
        private ScriptContext(Context context) {
            this.context = context;
        }

        /**
         * 等待当前 Context 的执行结束后关闭它。
         *
         * <p>如果当前线程正在通过该 Context 执行入口，则只记录延迟关闭请求，避免在 JavaScript 执行栈尚未退出时关闭 Context。</p>
         */
        private void close() {
            if (lock.isHeldByCurrentThread()) {
                closed = true;
                closePending = true;
                return;
            }
            lock.lock();
            try {
                if (closed) return;
                closed = true;
                context.close();
            } finally {
                lock.unlock();
            }
        }

        /** 在入口执行的 finally 阶段完成同线程触发的延迟关闭；没有待处理请求时不做操作。 */
        private void finishExecution() {
            if (!closePending) return;
            closePending = false;
            context.close();
        }
    }


    /**
     * 幂等地停止运行时并关闭其拥有的所有 Context。
     *
     * <p>首次调用会阻止后续分发，然后逐个等待各 Context 的公平锁并关闭它们；若关闭由正在执行的脚本触发，
     * 当前 Context 会在该入口返回后关闭。重复调用不执行额外操作。</p>
     */
    public void close(){
        if (!closed.compareAndSet(false, true)) return;
        try {
            scripts.values().forEach(ScriptContext::close);
        } finally {
            scripts.clear();
        }
    }
}
