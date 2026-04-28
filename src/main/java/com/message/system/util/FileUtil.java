package com.message.system.util;

import java.io.*;

/**
 * 文件工具类
 * 提供离线消息持久化所需的文件操作
 */
public class FileUtil {

    /**
     * 私有构造方法，防止实例化
     */
    private FileUtil() {
    }

    /**
     * 创建目录
     * 会递归创建所有不存在的父目录
     * 
     * @param path 目录路径
     * @return true表示成功，false表示失败
     */
    public static boolean createDirectory(String path) {
        try {
            File dir = new File(path);
            if (!dir.exists()) {
                boolean created = dir.mkdirs();
                if (created) {
                    LogUtil.debug("创建目录成功: " + path);
                }
                return created;
            }
            return true;
        } catch (Exception e) {
            LogUtil.error("创建目录失败: " + path, e);
            return false;
        }
    }

    /**
     * 将对象序列化到文件
     * 用于离线消息的持久化存储
     * 
     * @param path 文件路径
     * @param obj  要序列化的对象
     * @return true表示成功，false表示失败
     */
    public static boolean writeObject(String path, Object obj) {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(path))) {
            oos.writeObject(obj);
            oos.flush();
            LogUtil.debug("序列化对象到文件成功: " + path);
            return true;
        } catch (IOException e) {
            LogUtil.error("序列化对象到文件失败: " + path, e);
            return false;
        }
    }

    /**
     * 从文件反序列化对象
     * 用于从文件恢复离线消息
     * 
     * @param path 文件路径
     * @return 反序列化的对象，失败返回null
     */
    public static Object readObject(String path) {
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(path))) {
            Object obj = ois.readObject();
            LogUtil.debug("从文件反序列化对象成功: " + path);
            return obj;
        } catch (IOException | ClassNotFoundException e) {
            LogUtil.error("从文件反序列化对象失败: " + path, e);
            return null;
        }
    }

    /**
     * 检查文件是否存在
     * 
     * @param path 文件路径
     * @return true表示存在，false表示不存在
     */
    public static boolean exists(String path) {
        return new File(path).exists();
    }
}
