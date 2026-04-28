package com.message.system.common.constant;

/**
 * 系统常量类
 * 存储不可配置的系统级常量
 * 注意：可配置项请使用配置文件（client-config.json / server-config.json）
 */
public class Constant {
    // 消息相关
    public static final int MAX_RETRY_TIME = 3; // 最大重试次数
    public static final String OFFLINE_MSG_PATH = "./offline/"; // 离线消息存储路径

    // 状态常量
    public static final String STATUS_SUCCESS = "SUCCESS"; // 成功
    public static final String STATUS_FAIL = "FAIL"; // 失败

    /**
     * 私有构造方法，防止实例化
     */
    private Constant() {
    }
}
