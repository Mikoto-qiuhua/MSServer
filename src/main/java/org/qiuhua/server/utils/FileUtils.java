package org.qiuhua.server.utils;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.*;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;


public class FileUtils {


    @Getter
    private static final File dataFolder = new File(System.getProperty("user.dir"));



    /**
     * 创建一个指定路径的文件
     * @param path
     */
    public static void createFolder(String path){
        try {
            File folder = new File(dataFolder, path);
            if (!folder.exists()) {
                boolean success = folder.mkdirs();
                if (success) {
                    MSLogger.debug("成功创建文件夹: " + folder.getAbsolutePath());
                } else {
                    throw new IOException("无法创建文件夹: " + folder.getAbsolutePath());
                }
            } else {
                // 检查是否是文件夹而不是文件
                if (!folder.isDirectory()) {
                    throw new IOException(folder.getAbsolutePath() + " 已存在但不是文件夹！");
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("初始化 " + path + " 文件夹失败: ", e);
        }

    }






    /**
     * 从资源文件夹生成文件
     * @param resourcePath 资源路径
     * @param replace 是否覆盖原有的
     * @return
     */
    public static void saveResource(@NotNull String resourcePath, boolean replace) {
        if (!resourcePath.isEmpty()) {
            resourcePath = resourcePath.replace('\\', '/');
            InputStream in = getResource(resourcePath);
            if (in == null) {
                throw new IllegalArgumentException("嵌入资源 '" + resourcePath + "' 无法找到 " + dataFolder);
            } else {
                File outFile = new File(dataFolder, resourcePath);
                int lastIndex = resourcePath.lastIndexOf(47);
                File outDir = new File(dataFolder, resourcePath.substring(0, Math.max(lastIndex, 0)));
                if (!outDir.exists()) {
                    outDir.mkdirs();
                }

                try {
                    if (outFile.exists() && !replace) {
                        MSLogger.debug("无法保存 {} 到 {} 因为 {} 已经存在", outFile.getName(), outFile, outFile.getName());
                    } else {
                        OutputStream out = new FileOutputStream(outFile);
                        byte[] buf = new byte[1024];

                        int len;
                        while((len = in.read(buf)) > 0) {
                            out.write(buf, 0, len);
                        }

                        out.close();
                        in.close();
                    }
                } catch (IOException ex) {
                    MSLogger.warn("无法保存 {} 到 {}", outFile.getName(), outFile);
                }

            }
        } else {
            throw new IllegalArgumentException("ResourcePath 不能为 null 或为空");
        }
    }


    /**
     * 加载一个文件
     * @param path
     * @return
     */
    public static YamlConfiguration loadFile(String path){
        return YamlConfiguration.loadConfiguration(new File(dataFolder, path));
    }

    /**
     * 加载文件夹中的yml
     * @param path
     */
    public static Map<String, YamlConfiguration> loadFiles(String path){
        File folder = new File(dataFolder, path);
        Map<String, YamlConfiguration> map = new HashMap<>();
        // 检查文件夹是否存在且是一个文件夹
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            // 遍历文件夹中的所有文件和文件夹
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        // 如果是文件夹,则递归调用该方法,传入相对于dataFolder的相对路径
                        String subPath = path + File.separator + file.getName();
                        map.putAll(loadFiles(subPath));
                    } else if (file.isFile() && file.getName().endsWith(".yml")) {
                        // 检查文件是否是一个文件且以 .yml 结尾
                        // 加载文件的配置
                        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
                        String fileName = file.getName().replace(".yml", "");
                        if(map.containsKey(fileName)){
                            MSLogger.warn("出现重名配置 {} 请注意修改,本次将越过该配置读取", fileName);
                            continue;
                        }
                        map.put(fileName, config);
                    }
                }
            }
        }
        return map;
    }

    /**
     * 读取当前目录的子文件夹名称
     * @param path
     * @return
     */
    public static List<String> loadSubFilesName(String path){
        File folder = new File(dataFolder, path);
        return Arrays.stream(folder.listFiles(File::isDirectory))
                .map(File::getName)
                .collect(Collectors.toList());
    }



    /**
     * 读取文件夹中的全部文件文件名称
     * @param path
     * @return
     */
    public static List<String> loadFilesName(String path){
        File folder = new File(dataFolder, path);
        List<String> list = new ArrayList<>();
        // 检查文件夹是否存在且是一个文件夹
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            //遍历文件夹中的所有文件和文件夹
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        //如果是文件夹,则递归调用该方法,传入文件夹作为参数
                        list.addAll(loadFilesName(file.getPath()));
                    } else if (file.isFile()) {
                        String fileName = file.getName();
                        if(list.contains(fileName)){
                            MSLogger.warn("出现重名配置 {} 请注意修改,本次将越过该配置读取", fileName);
                            continue;
                        }
                        list.add(fileName);
                    }
                }
            }
        }
        return list;
    }


    /**
     * 将字符串内容写入到指定文件
     * @param file 目标文件
     * @param content 要写入的内容
     * @param charset 字符编码
     */
    public static void writeStringToFile(@NotNull File file, @NotNull String content, @NotNull Charset charset) {
        try {
            // 确保父目录存在
            File parentDir = file.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                boolean success = parentDir.mkdirs();
                if (!success) {
                    throw new IOException("无法创建父目录: " + parentDir.getAbsolutePath());
                }
            }

            // 写入文件内容
            try (OutputStream out = new FileOutputStream(file);
                 OutputStreamWriter writer = new OutputStreamWriter(out, charset)) {
                writer.write(content);
                writer.flush();
            }
        } catch (IOException ex) {
            MSLogger.error("无法写入文件 {}",ex , file.getAbsolutePath());
        }
    }

    /**
     * 将字符串内容写入到指定文件（使用默认UTF-8编码）
     * @param file 目标文件
     * @param content 要写入的内容
     */
    public static void writeStringToFile(@NotNull File file, @NotNull String content) {
        writeStringToFile(file, content, StandardCharsets.UTF_8);
    }

    /**
     * 从 classpath 资源目录复制文件到目标文件夹
     * @param resourcePath 资源路径（如 "worlds/settings.yml"）
     * @param targetFolder 目标文件夹
     * @return 是否复制成功
     */
    public static boolean copyResourceToFile(@NotNull String resourcePath, @NotNull File targetFolder) {
        if (resourcePath.isEmpty()) {
            throw new IllegalArgumentException("资源路径不能为空");
        }
        // 统一路径分隔符
        resourcePath = resourcePath.replace('\\', '/');
        // 自动提取资源文件名
        String fileName = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);

        // 确保目标文件夹存在
        if (!targetFolder.exists() && !targetFolder.mkdirs()) {
            MSLogger.warn("无法创建目标文件夹：{}", targetFolder.getAbsolutePath());
            return false;
        }
        // 目标文件路径
        File targetFile = new File(targetFolder, fileName);

        try (InputStream in = getResourceAsStream(resourcePath)) {
            if (in == null) {
                MSLogger.debug("资源文件不存在：{}", resourcePath);
                return false;
            }

            try (OutputStream out = new FileOutputStream(targetFile)) {
                byte[] buf = new byte[1024];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
                out.flush();
            }
            MSLogger.debug("成功复制资源 {} 到 {}", resourcePath, targetFile.getAbsolutePath());
            return true;
        } catch (IOException e) {
            MSLogger.warn("复制资源文件失败：{} -> {}", resourcePath, targetFile.getAbsolutePath());
            return false;
        }
    }

    /**
     * 从 classpath 获取资源文件的输入流
     * @param resourcePath 资源路径
     * @return 输入流，如果资源不存在则返回 null
     */
    @Nullable
    private static InputStream getResourceAsStream(@NotNull String resourcePath) {
        return Main.getInstance().getClass().getClassLoader().getResourceAsStream(resourcePath);
    }


    @Nullable
    private static InputStream getResource(@NotNull String filename) {
        try {
            URL url = Main.getInstance().getClass().getClassLoader().getResource(filename);
            if (url == null) {
                return null;
            } else {
                URLConnection connection = url.openConnection();
                connection.setUseCaches(false);
                return connection.getInputStream();
            }
        } catch (IOException var4) {
            return null;
        }
    }

}