package com.message.system.config;

/**
 * 服务端专属配置类（单例模式）
 * 管理服务端特有的配置参数
 */
public class ServerConfig {
    private static ServerConfig instance;

    // ========== 服务端配置 ==========
    private int maxConnections = 100; // 最大并发连接数
    private boolean enableOfflineMsg = true; // 是否启用离线消息
    private boolean enableStatistics = true; // 是否启用统计功能
    private boolean enableHeartbeat = true; // 是否启用心跳检测

    /**
     * 私有构造方法，防止外部实例化
     */
    private ServerConfig() {
    }

    /**
     * 获取配置实例（线程安全）
     * 
     * @return ServerConfig实例
     */
    public static synchronized ServerConfig getInstance() {
        if (instance == null) {
            instance = new ServerConfig();
        }
        return instance;
    }

    public int getMaxConnections() {
        return maxConnections;
    }

    public void setMaxConnections(int maxConnections) {
        this.maxConnections = maxConnections;
    }

    public boolean isEnableOfflineMsg() {
        return enableOfflineMsg;
    }

    public void setEnableOfflineMsg(boolean enableOfflineMsg) {
        this.enableOfflineMsg = enableOfflineMsg;
    }

    public boolean isEnableStatistics() {
        return enableStatistics;
    }

    public void setEnableStatistics(boolean enableStatistics) {
        this.enableStatistics = enableStatistics;
    }

    public boolean isEnableHeartbeat() {
        return enableHeartbeat;
    }

    public void setEnableHeartbeat(boolean enableHeartbeat) {
        this.enableHeartbeat = enableHeartbeat;
    }

    @Override
    public String toString() {
        return "ServerConfig{" +
                "maxConnections=" + maxConnections +
                ", enableOfflineMsg=" + enableOfflineMsg +
                ", enableStatistics=" + enableStatistics +
                ", enableHeartbeat=" + enableHeartbeat +
                '}';
    }
}
