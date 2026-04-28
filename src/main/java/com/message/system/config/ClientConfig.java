package com.message.system.config;

import com.message.system.util.ConfigLoader;
import java.util.Map;

/**
 * 客户端专属配置类（单例模式）
 * 管理客户端特有的配置参数
 * 支持从JSON文件加载配置
 */
public class ClientConfig {
    private static ClientConfig instance;

    // ========== 客户端配置 ==========
    private String serverIp = "localhost"; // 服务端IP地址
    private int serverPort = 8888; // 服务端端口
    private boolean autoReconnect = true; // 是否自动重连
    private int reconnectInterval = 5000; // 重连间隔(ms)
    private int maxReconnectTimes = 5; // 最大重连次数
    private boolean enableHeartbeat = true; // 是否启用心跳检测

    /**
     * 私有构造方法，防止外部实例化
     * 自动加载JSON配置文件
     */
    private ClientConfig() {
        loadFromJson();
    }

    /**
     * 从JSON文件加载配置
     */
    private void loadFromJson() {
        Map<String, Object> config = ConfigLoader.loadConfig("client-config.json");
        if (!config.isEmpty()) {
            this.serverIp = ConfigLoader.getString(config, "serverIp", this.serverIp);
            this.serverPort = ConfigLoader.getInt(config, "serverPort", this.serverPort);
            this.autoReconnect = ConfigLoader.getBoolean(config, "autoReconnect", this.autoReconnect);
            this.reconnectInterval = ConfigLoader.getInt(config, "reconnectInterval", this.reconnectInterval);
            this.maxReconnectTimes = ConfigLoader.getInt(config, "maxReconnectTimes", this.maxReconnectTimes);
            this.enableHeartbeat = ConfigLoader.getBoolean(config, "enableHeartbeat", this.enableHeartbeat);
        }
    }

    /**
     * 获取配置实例（线程安全）
     * 
     * @return ClientConfig实例
     */
    public static synchronized ClientConfig getInstance() {
        if (instance == null) {
            instance = new ClientConfig();
        }
        return instance;
    }

    public String getServerIp() {
        return serverIp;
    }

    public void setServerIp(String serverIp) {
        this.serverIp = serverIp;
    }

    public int getServerPort() {
        return serverPort;
    }

    public void setServerPort(int serverPort) {
        this.serverPort = serverPort;
    }

    public boolean isAutoReconnect() {
        return autoReconnect;
    }

    public void setAutoReconnect(boolean autoReconnect) {
        this.autoReconnect = autoReconnect;
    }

    public int getReconnectInterval() {
        return reconnectInterval;
    }

    public void setReconnectInterval(int reconnectInterval) {
        this.reconnectInterval = reconnectInterval;
    }

    public int getMaxReconnectTimes() {
        return maxReconnectTimes;
    }

    public void setMaxReconnectTimes(int maxReconnectTimes) {
        this.maxReconnectTimes = maxReconnectTimes;
    }

    public boolean isEnableHeartbeat() {
        return enableHeartbeat;
    }

    public void setEnableHeartbeat(boolean enableHeartbeat) {
        this.enableHeartbeat = enableHeartbeat;
    }

    @Override
    public String toString() {
        return "ClientConfig{" +
                "serverIp='" + serverIp + '\'' +
                ", serverPort=" + serverPort +
                ", autoReconnect=" + autoReconnect +
                ", reconnectInterval=" + reconnectInterval +
                ", maxReconnectTimes=" + maxReconnectTimes +
                ", enableHeartbeat=" + enableHeartbeat +
                '}';
    }
}
