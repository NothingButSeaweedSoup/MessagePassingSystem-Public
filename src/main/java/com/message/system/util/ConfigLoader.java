package com.message.system.util;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 配置文件加载工具类
 * 支持从JSON文件加载配置
 */
public class ConfigLoader {

    private static final Gson gson = new Gson();

    /**
     * 从JSON文件加载配置
     * 优先从外部文件加载，如果不存在则从resources加载
     * 
     * @param fileName 配置文件名
     * @return 配置Map
     */
    public static Map<String, Object> loadConfig(String fileName) {
        Map<String, Object> config = new HashMap<>();

        // 1. 尝试从当前目录加载（外部配置）
        File externalFile = new File(fileName);
        if (externalFile.exists()) {
            try {
                String content = new String(Files.readAllBytes(Paths.get(fileName)));
                config = parseJson(content);
                LogUtil.info("已加载外部配置文件: " + fileName);
                return config;
            } catch (IOException e) {
                LogUtil.warn("读取外部配置文件失败: " + fileName);
            }
        }

        // 2. 从resources加载（内置配置）
        try (InputStream is = ConfigLoader.class.getClassLoader().getResourceAsStream(fileName)) {
            if (is != null) {
                String content = new String(is.readAllBytes());
                config = parseJson(content);
                LogUtil.info("已加载内置配置文件: " + fileName);
            } else {
                LogUtil.warn("配置文件不存在: " + fileName);
            }
        } catch (IOException e) {
            LogUtil.error("读取配置文件失败: " + fileName, e);
        }

        return config;
    }

    /**
     * 使用Gson解析JSON字符串
     * 
     * @param json JSON字符串
     * @return 配置Map
     */
    private static Map<String, Object> parseJson(String json) {
        try {
            return gson.fromJson(json, new TypeToken<Map<String, Object>>() {
            }.getType());
        } catch (Exception e) {
            LogUtil.error("JSON解析失败", e);
            return new HashMap<>();
        }
    }

    /**
     * 获取字符串配置
     * 
     * @param config       配置Map
     * @param key          键
     * @param defaultValue 默认值
     * @return 配置值
     */
    public static String getString(Map<String, Object> config, String key, String defaultValue) {
        Object value = config.get(key);
        return value != null ? value.toString() : defaultValue;
    }

    /**
     * 获取整数配置
     * 
     * @param config       配置Map
     * @param key          键
     * @param defaultValue 默认值
     * @return 配置值
     */
    public static int getInt(Map<String, Object> config, String key, int defaultValue) {
        Object value = config.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    /**
     * 获取布尔配置
     * 
     * @param config       配置Map
     * @param key          键
     * @param defaultValue 默认值
     * @return 配置值
     */
    public static boolean getBoolean(Map<String, Object> config, String key, boolean defaultValue) {
        Object value = config.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        return defaultValue;
    }
}
