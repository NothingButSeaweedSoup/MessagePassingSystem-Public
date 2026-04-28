package com.message.system.communication.heartbeat;

import com.message.system.common.constant.MessageType;
import com.message.system.common.entity.Message;
import com.message.system.communication.sender.MessageSender;
import com.message.system.config.SystemConfig;
import com.message.system.util.LogUtil;

import java.net.Socket;
import java.util.Timer;
import java.util.TimerTask;

/**
 * 心跳检测管理类
 * 定时发送心跳消息，检测连接有效性
 * 处理心跳超时，触发重连机制
 * 体现操作系统的进程状态监控和定时器机制
 */
public class HeartbeatManager {

    private Timer heartbeatTimer; // 心跳定时器
    private long lastHeartbeatTime; // 最后一次心跳时间
    private int heartbeatInterval; // 心跳间隔(ms)
    private int heartbeatTimeout; // 心跳超时时间(ms)
    private boolean isRunning; // 运行状态

    private Socket socket; // Socket连接
    private String clientId; // 客户端ID
    private MessageSender sender; // 消息发送器

    private HeartbeatListener listener; // 心跳监听器

    /**
     * 构造方法
     * 从配置中读取心跳参数
     */
    public HeartbeatManager() {
        SystemConfig config = SystemConfig.getInstance();
        this.heartbeatInterval = config.getHeartbeatInterval();
        this.heartbeatTimeout = config.getHeartbeatTimeout();
        this.sender = new MessageSender();
        this.isRunning = false;
    }

    /**
     * 构造方法（指定心跳参数）
     * 
     * @param heartbeatInterval 心跳间隔(ms)
     * @param heartbeatTimeout  心跳超时时间(ms)
     */
    public HeartbeatManager(int heartbeatInterval, int heartbeatTimeout) {
        this.heartbeatInterval = heartbeatInterval;
        this.heartbeatTimeout = heartbeatTimeout;
        this.sender = new MessageSender();
        this.isRunning = false;
    }

    /**
     * 启动心跳检测
     * 
     * @param socket   Socket连接
     * @param clientId 客户端ID
     */
    public void startHeartbeat(Socket socket, String clientId) {
        if (isRunning) {
            LogUtil.warn("心跳检测已经在运行中");
            return;
        }

        this.socket = socket;
        this.clientId = clientId;
        this.isRunning = true;
        this.lastHeartbeatTime = System.currentTimeMillis();

        // 创建定时器
        heartbeatTimer = new Timer("HeartbeatTimer-" + clientId, true);

        // 定时发送心跳
        heartbeatTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                if (isRunning) {
                    sendHeartbeat();
                    checkHeartbeatTimeout();
                }
            }
        }, heartbeatInterval, heartbeatInterval);

        LogUtil.info("心跳检测已启动: " + clientId + " (间隔: " + heartbeatInterval + "ms)");
    }

    /**
     * 停止心跳检测
     */
    public void stopHeartbeat() {
        if (!isRunning) {
            return;
        }

        isRunning = false;

        if (heartbeatTimer != null) {
            heartbeatTimer.cancel();
            heartbeatTimer = null;
        }

        LogUtil.info("心跳检测已停止: " + clientId);
    }

    /**
     * 发送心跳消息
     */
    private void sendHeartbeat() {
        if (socket == null || socket.isClosed()) {
            LogUtil.warn("Socket已关闭，无法发送心跳");
            handleHeartbeatTimeout();
            return;
        }

        try {
            // 创建心跳消息
            Message heartbeatMsg = new Message(clientId, null, null, MessageType.HEARTBEAT);

            // 发送心跳
            boolean success = sender.send(socket, heartbeatMsg);

            if (success) {
                lastHeartbeatTime = System.currentTimeMillis();
                LogUtil.debug("心跳发送成功: " + clientId);

                // 通知监听器
                if (listener != null) {
                    listener.onHeartbeatSent(clientId);
                }
            } else {
                LogUtil.warn("心跳发送失败: " + clientId);
            }

        } catch (Exception e) {
            LogUtil.error("发送心跳时发生异常: " + clientId, e);
        }
    }

    /**
     * 检查心跳超时
     */
    private void checkHeartbeatTimeout() {
        long currentTime = System.currentTimeMillis();
        long elapsed = currentTime - lastHeartbeatTime;

        if (elapsed > heartbeatTimeout) {
            LogUtil.warn("心跳超时: " + clientId + " (超时: " + elapsed + "ms)");
            handleHeartbeatTimeout();
        }
    }

    /**
     * 处理心跳超时
     */
    private void handleHeartbeatTimeout() {
        LogUtil.error("心跳超时，连接可能已断开: " + clientId);

        // 停止心跳
        stopHeartbeat();

        // 通知监听器
        if (listener != null) {
            listener.onHeartbeatTimeout(clientId);
        }
    }

    /**
     * 更新最后心跳时间
     * 当收到对方的心跳响应时调用
     */
    public void updateHeartbeatTime() {
        this.lastHeartbeatTime = System.currentTimeMillis();
        LogUtil.debug("心跳时间已更新: " + clientId);
    }

    /**
     * 检查连接是否存活
     * 
     * @return true表示存活，false表示可能已断开
     */
    public boolean isAlive() {
        if (!isRunning) {
            return false;
        }

        long currentTime = System.currentTimeMillis();
        long elapsed = currentTime - lastHeartbeatTime;

        return elapsed <= heartbeatTimeout;
    }

    /**
     * 获取距离上次心跳的时间(ms)
     * 
     * @return 距离上次心跳的时间
     */
    public long getTimeSinceLastHeartbeat() {
        return System.currentTimeMillis() - lastHeartbeatTime;
    }

    /**
     * 设置心跳监听器
     * 
     * @param listener 监听器
     */
    public void setHeartbeatListener(HeartbeatListener listener) {
        this.listener = listener;
    }

    /**
     * 获取心跳间隔
     * 
     * @return 心跳间隔(ms)
     */
    public int getHeartbeatInterval() {
        return heartbeatInterval;
    }

    /**
     * 设置心跳间隔
     * 
     * @param heartbeatInterval 心跳间隔(ms)
     */
    public void setHeartbeatInterval(int heartbeatInterval) {
        this.heartbeatInterval = heartbeatInterval;
    }

    /**
     * 获取心跳超时时间
     * 
     * @return 心跳超时时间(ms)
     */
    public int getHeartbeatTimeout() {
        return heartbeatTimeout;
    }

    /**
     * 设置心跳超时时间
     * 
     * @param heartbeatTimeout 心跳超时时间(ms)
     */
    public void setHeartbeatTimeout(int heartbeatTimeout) {
        this.heartbeatTimeout = heartbeatTimeout;
    }

    /**
     * 检查是否正在运行
     * 
     * @return true表示正在运行，false表示未运行
     */
    public boolean isRunning() {
        return isRunning;
    }

    /**
     * 心跳监听器接口
     */
    public interface HeartbeatListener {
        /**
         * 心跳发送成功时回调
         * 
         * @param clientId 客户端ID
         */
        void onHeartbeatSent(String clientId);

        /**
         * 心跳超时时回调
         * 
         * @param clientId 客户端ID
         */
        void onHeartbeatTimeout(String clientId);
    }
}
