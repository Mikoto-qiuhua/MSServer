package org.qiuhua.server.arcartx.util;

import java.io.ByteArrayOutputStream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * 字节数组工具类 - 提供数据压缩和解压缩功能
 * 使用GZIP格式进行压缩，包含压缩阈值判断和线程安全的压缩器池
 */
public class ByteArrayUtils {

    /** 压缩阈值：小于此大小的数据不进行压缩（单位：字节） */
    private static final int COMPRESSION_THRESHOLD = 256;

    /** 最大解压后数据大小（2MB），防止内存溢出 */
    private static final int MAX_DECOMPRESSED_SIZE = 0x200000;

    /** 线程本地压缩器池 */
    private static final ThreadLocal<Deflater> deflaterPool = ThreadLocal.withInitial(() -> new Deflater(Deflater.BEST_SPEED, true));

    /** 线程本地解压缩器池 */
    private static final ThreadLocal<Inflater> inflaterPool = ThreadLocal.withInitial(() -> new Inflater(true));


    /**
     * 根据需要压缩数据
     * <p>
     * 如果数据长度小于阈值（256字节），则直接返回原数据；
     * 否则进行 GZIP 格式压缩。
     *
     * @param data 原始字节数组
     * @return 压缩后的数据（如果满足条件）或原始数据
     */
    public static byte[] compressIfNeeded(byte[] data) {
        if (data.length < COMPRESSION_THRESHOLD) {
            return data;
        }
        return compressGzip(data);
    }

    /**
     * GZIP 格式压缩（RFC 1952）
     * <p>
     * 生成标准的 GZIP 格式：
     * <ul>
     *   <li>10 字节头部（固定魔数 0x1F 0x8B，压缩方法 DEFLATE，标志和时间戳均为 0）</li>
     *   <li>压缩数据（DEFLATE 算法）</li>
     *   <li>8 字节尾部（4 字节 CRC32 校验值 + 4 字节原始数据长度（小端序））</li>
     * </ul>
     *
     * @param data 待压缩的原始数据
     * @return GZIP 格式的压缩数据
     */
    private static byte[] compressGzip(byte[] data) {
        // 预估压缩后大小：原始大小 70% 或 64 字节的最小值
        int estimatedSize = Math.max((int) (data.length * 0.7), 64);
        ByteArrayOutputStream output = new ByteArrayOutputStream(estimatedSize + 18);

        // 写入 GZIP 头部（10 字节）
        byte[] header = {
                0x1F, (byte) 0x8B,  // 魔数
                0x08,               // 压缩方法：DEFLATE
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00  // 标志位、时间戳等（全部为 0）
        };
        output.write(header, 0, header.length);

        // 从线程池获取压缩器并重置
        Deflater deflater = deflaterPool.get();
        deflater.reset();
        deflater.setInput(data);
        deflater.finish();

        // 压缩数据
        byte[] buffer = new byte[1024];
        while (!deflater.finished()) {
            int count = deflater.deflate(buffer);
            output.write(buffer, 0, count);
        }

        // 计算 CRC32 校验值
        CRC32 crc = new CRC32();
        crc.update(data);
        int crcValue = (int) crc.getValue();

        // 写入 GZIP 尾部（8 字节）
        int size = data.length;
        byte[] trailer = {
                (byte) (crcValue & 0xFF),
                (byte) ((crcValue >> 8) & 0xFF),
                (byte) ((crcValue >> 16) & 0xFF),
                (byte) ((crcValue >> 24) & 0xFF),
                (byte) (size & 0xFF),
                (byte) ((size >> 8) & 0xFF),
                (byte) ((size >> 16) & 0xFF),
                (byte) ((size >> 24) & 0xFF)
        };
        output.write(trailer, 0, trailer.length);

        return output.toByteArray();
    }

    /**
     * 解压缩数据
     * <p>
     * 自动检测数据是否为 GZIP 格式（检查前两字节是否为 0x1F 0x8B），
     * 若是则进行 GZIP 解压，否则直接返回原数据。
     *
     * @param data 待解压缩的数据
     * @return 解压缩后的原始数据（如果是 GZIP 格式）或原数据
     */
    public static byte[] decompress(byte[] data) {
        if (data.length < 2) {
            return data;
        }
        // 检查 GZIP 魔数
        if (data[0] == 0x1F && data[1] == (byte) 0x8B) {
            return decompressGzip(data);
        }
        return data;
    }

    /**
     * GZIP 格式解压缩
     * <p>
     * 从 GZIP 格式的数据中提取原始数据。
     * 流程：
     * <ol>
     *   <li>验证数据长度至少为 18 字节（10 头部 + 至少 1 字节压缩数据 + 8 尾部）</li>
     *   <li>从尾部读取原始数据大小（最后 4 字节，小端序）</li>
     *   <li>检查原始大小是否在合法范围内（≤ 2MB），否则抛出异常</li>
     *   <li>使用 Inflater 解压中间部分（跳过 10 字节头部，排除 8 字节尾部）</li>
     *   <li>使用 ByteArrayOutputStream 动态收集解压数据，并累计解压大小，超过上限则抛出异常</li>
     * </ol>
     *
     * @param data GZIP 格式的压缩数据
     * @return 解压缩后的原始数据
     * @throws IllegalArgumentException 如果原始大小超过 2MB 或解压过程中数据超限
     * @throws RuntimeException 如果解压过程中发生其他异常（如数据损坏）
     */
    private static byte[] decompressGzip(byte[] data) {
        // 最小长度：10 字节头部 + 至少 1 字节压缩数据 + 8 字节尾部
        if (data.length < 18) {
            return data;
        }

        // 从尾部读取原始大小（最后 4 字节，小端序）
        int declaredSize = (data[data.length - 4] & 0xFF) |
                ((data[data.length - 3] & 0xFF) << 8) |
                ((data[data.length - 2] & 0xFF) << 16) |
                ((data[data.length - 1] & 0xFF) << 24);

        // 检查原始大小是否合法（≥0 且 ≤ MAX_DECOMPRESSED_SIZE）
        if (declaredSize < 0 || declaredSize > MAX_DECOMPRESSED_SIZE) {
            throw new IllegalArgumentException("非法的解压长度: " + declaredSize);
        }

        // 从线程池获取解压缩器并重置
        Inflater inflater = inflaterPool.get();
        inflater.reset();

        // 设置输入数据：从第 10 个字节开始，长度为 data.length - 18（排除头部和尾部）
        inflater.setInput(data, 10, data.length - 18);

        // 使用 ByteArrayOutputStream 动态收集解压结果
        ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(declaredSize, 64));
        byte[] buffer = new byte[8192];
        int total = 0;

        while (!inflater.finished()) {
            try {
                int count = inflater.inflate(buffer);
                if (count == 0) {
                    // 如果 inflate 返回 0 且未结束，可能是需要更多输入或数据损坏
                    if (inflater.needsInput() || inflater.needsDictionary()) {
                        break;
                    }
                }
                total += count;
                // 检查累积解压大小是否超过上限
                if (total > MAX_DECOMPRESSED_SIZE) {
                    throw new IllegalArgumentException("解压数据超过上限 " + MAX_DECOMPRESSED_SIZE + " 字节");
                }
                output.write(buffer, 0, count);
            } catch (Exception e) {
                // 将其他异常（如 DataFormatException）包装为 RuntimeException 抛出
                throw new RuntimeException(e);
            }
        }

        return output.toByteArray();
    }

    /** 释放出站编码工作线程持有的原生压缩器资源。 */
    public static void releaseCompressionResources() {
        Deflater deflater = deflaterPool.get();
        deflater.end();
        deflaterPool.remove();
    }

}
