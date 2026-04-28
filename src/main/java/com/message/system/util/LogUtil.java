package com.message.system.util;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 日志工具类
 * 提供统一的日志输出接口，支持不同日志级别
 * 所有方法为静态方法，无需创建实例
 */
public class LogUtil {

    // 日志级别
    private static final String LEVEL_INFO = "INFO";
    private static final String LEVEL_ERROR = "ERROR";
    private static final String LEVEL_DEBUG = "DEBUG";
    private static final String LEVEL_WARN = "WARN";

    // 时间格式化器
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    // 是否启用DEBUG日志（默认关闭）
    private static boolean debugEnabled = false;

    // ANSI颜色码（用于控制台彩色输出）
    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_RED = "\u001B[31m";
    private static final String ANSI_GREEN = "\u001B[32m";
    private static final String ANSI_YELLOW = "\u001B[33m";
    private static final String ANSI_BLUE = "\u001B[34m";

    /**
     * 私有构造方法，防止实例化
     */
    private LogUtil() {
    }

    /**
     * 输出INFO级别日志
     * 
     * @param message 日志信息
     */
    public static void info(String message) {
        String log = formatLog(LEVEL_INFO, message);
        System.out.println(ANSI_GREEN + log + ANSI_RESET);
    }

    /**
     * 输出ERROR级别日志
     * 
     * @param message 日志信息
     */
    public static void error(String message) {
        String log = formatLog(LEVEL_ERROR, message);
        System.err.println(ANSI_RED + log + ANSI_RESET);
    }

    /**
     * 输出ERROR级别日志（带异常信息）
     * 
     * @param message 日志信息
     * @param e       异常对象
     */
    public static void error(String message, Exception e) {
        String log = formatLog(LEVEL_ERROR, message + " - " + e.getMessage());
        System.err.println(ANSI_RED + log + ANSI_RESET);
        if (debugEnabled) {
            e.printStackTrace();
        }
    }

    /**
     * 输出WARN级别日志
     * 
     * @param message 日志信息
     */
    public static void warn(String message) {
        String log = formatLog(LEVEL_WARN, message);
        System.out.println(ANSI_YELLOW + log + ANSI_RESET);
    }

    /**
     * 输出DEBUG级别日志
     * 只有在debugEnabled为true时才输出
     * 
     * @param message 日志信息
     */
    public static void debug(String message) {
        if (debugEnabled) {
            String log = formatLog(LEVEL_DEBUG, message);
            System.out.println(ANSI_BLUE + log + ANSI_RESET);
        }
    }

    /**
     * 格式化日志信息
     * 格式：[时间] [级别] 消息内容
     * 
     * @param level   日志级别
     * @param message 日志信息
     * @return 格式化后的日志字符串
     */
    private static String formatLog(String level, String message) {
        String timestamp = DATE_FORMAT.format(new Date());
        return String.format("[%s] [%s] %s", timestamp, level, message);
    }

    /**
     * 启用DEBUG日志
     */
    public static void enableDebug() {
        debugEnabled = true;
        info("DEBUG日志已启用");
    }

    /**
     * 禁用DEBUG日志
     */
    public static void disableDebug() {
        debugEnabled = false;
        info("DEBUG日志已禁用");
    }

    /**
     * 检查DEBUG是否启用
     * 
     * @return true表示启用，false表示禁用
     */
    public static boolean isDebugEnabled() {
        return debugEnabled;
    }

    /**
     * 输出分隔线（用于美化日志输出）
     */
    public static void separator() {
        System.out.println("========================================");
    }

    /**
     * 输出带标题的分隔线
     * 
     * @param title 标题
     */
    public static void separator(String title) {
        System.out.println("========== " + title + " ==========");
    }
}
