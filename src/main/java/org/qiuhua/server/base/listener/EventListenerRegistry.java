package org.qiuhua.server.base.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.Event;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import org.qiuhua.server.Main;
import org.qiuhua.server.utils.logger.MSLogger;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 事件监听器注册器
 * 负责扫描并注册带有 @EventListener 注解的方法
 */
public class EventListenerRegistry {

    /**
     * 第1个触发的监听器节点
     */
    public static final EventNode<Event> LOWEST = EventNode.type("LOWEST", EventFilter.ALL);

    /**
     * 第2个触发的监听器节点
     */
    public static final EventNode<Event> LOW = EventNode.type("LOW", EventFilter.ALL);

    /**
     * 第3个触发的监听器节点
     */
    public static final EventNode<Event> NORMAL = EventNode.type("NORMAL", EventFilter.ALL);

    /**
     * 第4个触发的监听器节点
     */
    public static final EventNode<Event> HIGH = EventNode.type("HIGH", EventFilter.ALL);

    /**
     * 第5个触发的监听器节点
     */
    public static final EventNode<Event> HIGHEST = EventNode.type("HIGHEST", EventFilter.ALL);

    /**
     * 第6个触发的监听器节点
     */
    public static final EventNode<Event> MONITOR = EventNode.type("MONITOR", EventFilter.ALL);



    /**
     * 优先级节点映射
     */
    private static final Map<EventPriority, EventNode<Event>> priorityNodes = new HashMap<>();

    /**
     * 获取监听器优先级节点
     * @param eventPriority
     * @return
     */
    public static EventNode<Event> getEventNode(EventPriority eventPriority){
        return priorityNodes.get(eventPriority);
    }


    static {
        MinecraftServer.getGlobalEventHandler().addChild(LOWEST).setPriority(0);
        MinecraftServer.getGlobalEventHandler().addChild(LOW).setPriority(5);
        MinecraftServer.getGlobalEventHandler().addChild(NORMAL).setPriority(10);
        MinecraftServer.getGlobalEventHandler().addChild(HIGH).setPriority(15);
        MinecraftServer.getGlobalEventHandler().addChild(HIGHEST).setPriority(20);
        MinecraftServer.getGlobalEventHandler().addChild(MONITOR).setPriority(99);

        priorityNodes.put(EventPriority.LOWEST, LOWEST);
        priorityNodes.put(EventPriority.LOW, LOW);
        priorityNodes.put(EventPriority.NORMAL, NORMAL);
        priorityNodes.put(EventPriority.HIGH, HIGH);
        priorityNodes.put(EventPriority.HIGHEST, HIGHEST);
        priorityNodes.put(EventPriority.MONITOR, MONITOR);

    }

    /**
     * 注册对象中所有带有 @EventListener 注解的方法
     * @param listener 监听器对象实例
     */
    public static void register(Object listener){
        Class<?> clazz = listener.getClass();
        
        for(Method method : clazz.getDeclaredMethods()){
            //检查方法是否带有 @EventListener 注解
            if(!method.isAnnotationPresent(EventListener.class)){
                continue;
            }

            // 获取注解信息
            EventListener eventAnnotation = method.getAnnotation(EventListener.class);
            EventPriority priority = eventAnnotation.priority();

            //检查方法参数
            Class<?>[] paramTypes = method.getParameterTypes();
            if(paramTypes.length != 1){
                MSLogger.warn("方法 {} 的 @EventListener 注解方法必须只有一个参数", method.getName());
                continue;
            }

            //检查第一个参数是否为 Event 类型
            Class<?> eventType = paramTypes[0];
            if(!Event.class.isAssignableFrom(eventType)){
                MSLogger.warn("方法 {} 的参数类型 {} 不是 Event 的子类", method.getName(), eventType.getName());
                continue;
            }

            //获取对应的优先级节点
            EventNode<Event> node = priorityNodes.get(priority);
            if (node == null){
                MSLogger.warn("未找到优先级 {} 对应的节点", priority);
                continue;
            }

            //设置方法可访问（如果需要）
            method.setAccessible(true);

            //注册监听器 - 使用强制类型转换
            node.addListener((Class<Event>) eventType, event -> {
                try{
                    method.invoke(listener, event);
                }catch(Exception e) {
                    MSLogger.error("执行事件监听器方法 {} 时发生错误 ", e, method.getName());
                }
            });

            MSLogger.debug("已注册监听器: 类={}, 方法={}, 事件={}, 优先级={}",
                clazz.getSimpleName(), method.getName(), eventType.getSimpleName(), priority);
        }
    }

    /**
     * 批量注册多个监听器对象
     * @param listeners 监听器对象数组
     */
    public static void register(Object... listeners) {
        for (Object listener : listeners) {
            register(listener);
        }
    }



}
