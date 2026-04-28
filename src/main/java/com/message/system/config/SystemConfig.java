package com.message.system.config;

import com.message.system.util.ConfigLoader;
import java.util.Map;

/**
 * 全局配置类（单例模式）
 * 管理服务端和客户端的通用配置参数
 * 支持从JSON文件加载配置
 */
public class SystemConfig {
    private static SystemConfig instance;

    // ========== 网络配置 ==========
    private int port = 8888; // 默认服务端口
    private int bufferSize = 1024; // 缓冲区大小
    private int connectTimeout = 5000; // 连接超时时间(ms)

    // ========== 线程池配置 ==========
    private int corePoolSize = 10; // 核心线程数
    private int maxPoolSize = 50; // 最大线程数
    private int keepAliveTime = 60; // 线程空闲存活时间(秒)

    // ========== 心跳配置 ==========
    private int heartbeatInterval = 30000; // 心跳间隔(ms)
    private int heartbeatTimeout = 60000; // 心跳超时时间(ms)

    // ========== 消息配置 ==========
    private int maxRetryTimes = 3; // 消息最大重试次数
    private String offlineMsgPath = "./offline/"; // 离线消息存储路径

    /**
     * 私有构造方法，防止外部实例化
     * 自动加载JSON配置文件
     */
    private SystemConfig() {
        loadFromJson();
    }

    /**
     * 从JSON文件加载配置
     */
    private void loadFromJson() {
        Map<String, Object> config = ConfigLoader.loadConfig("server-config.json");
        if (!config.isEmpty()) {
            this.port = ConfigLoader.getInt(config, "port", this.port);
            this.corePoolSize = ConfigLoader.getInt(config, "corePoolSize", this.corePoolSize);
            this.maxPoolSize = ConfigLoader.getInt(config, "maxPoolSize", this.maxPoolSize);
            this.heartbeatInterval = ConfigLoader.getInt(config, "heartbeatInterval", this.heartbeatInterval);
            this.heartbeatTimeout = ConfigLoader.getInt(config, "heartbeatTimeout", this.heartbeatTimeout);
        }
    }

    /**
     * 获取配置实例（线程安全）
     * 
     * @return SystemConfig实例
     */
    public static synchronized SystemConfig getInstance() {
        if (instance == null) {
            instance = new SystemConfig();
        }
        return instance;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public int getBufferSize() {
        return bufferSize;
    }

    public void setBufferSize(int bufferSize) {
        this.bufferSize = bufferSize;
    }

    public int getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(int connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public int getCorePoolSize() {
        return corePoolSize;
    }

    public void setCorePoolSize(int corePoolSize) {
        this.corePoolSize = corePoolSize;
    }

    public int getMaxPoolSize() {
        return maxPoolSize;
    }

    public void setMaxPoolSize(int maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    public int getKeepAliveTime() {
        return keepAliveTime;
    }

    public void setKeepAliveTime(int keepAliveTime) {
        this.keepAliveTime = keepAliveTime;
    }

    public int getHeartbeatInterval() {
        return heartbeatInterval;
    }

    public void setHeartbeatInterval(int heartbeatInterval) {
        this.heartbeatInterval = heartbeatInterval;
    }

    public int getHeartbeatTimeout() {
        return heartbeatTimeout;
    }

    public void setHeartbeatTimeout(int heartbeatTimeout) {
        this.heartbeatTimeout = heartbeatTimeout;
    }

    public int getMaxRetryTimes() {
        return maxRetryTimes;
    }

    public void setMaxRetryTimes(int maxRetryTimes) {
        this.maxRetryTimes = maxRetryTimes;
    }

    public String getOfflineMsgPath() {
        return offlineMsgPath;
    }

    public void setOfflineMsgPath(String offlineMsgPath) {
        this.offlineMsgPath = offlineMsgPath;
    }

    @Override
    public String toString() {
        return "SystemConfig{" +
                "port=" + port +
                ", bufferSize=" + bufferSize +
                ", connectTimeout=" + connectTimeout +
                ", corePoolSize=" + corePoolSize +
                ", maxPoolSize=" + maxPoolSize +
                ", keepAliveTime=" + keepAliveTime +
                ", heartbeatInterval=" + heartbeatInterval +
                ", heartbeatTimeout=" + heartbeatTimeout +
                ", maxRetryTimes=" + maxRetryTimes +
                ", offlineMsgPath='" + offlineMsgPath + '\'' +
                '}';
    }
}
