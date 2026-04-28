package com.message.system.business.client;

import com.message.system.common.constant.MessageType;
import com.message.system.common.entity.Message;
import com.message.system.common.exception.CommException;
import com.message.system.communication.buffer.MessageBuffer;
import com.message.system.communication.heartbeat.HeartbeatManager;
import com.message.system.communication.receiver.MessageReceiver;
import com.message.system.communication.sender.MessageSender;
import com.message.system.config.ClientConfig;
import com.message.system.network.client.ClientNetwork;
import com.message.system.util.LogUtil;

import java.net.Socket;

/**
 * 客户端业务核心类
 * 协调客户端的业务逻辑，处理用户的操作请求
 * 管理消息的发送和接收，处理服务端的响应
 */
public class ClientBiz {

    private String clientId; // 客户端ID
    private ClientNetwork clientNetwork; // 客户端网络管理器
    private Socket socket; // Socket连接

    private MessageSender sender; // 消息发送器
    private MessageReceiver receiver; // 消息接收器
    private MessageBuffer sendBuffer; // 发送缓冲区
    private MessageDistributor distributor; // 消息分发器

    private Thread receiveThread; // 接收线程
    private Thread sendThread; // 发送线程
    private volatile boolean running; // 运行状态

    private HeartbeatManager heartbeatManager; // 心跳管理器

    private int sentMessageCount; // 已发送消息数
    private int receivedMessageCount; // 已接收消息数

    /**
     * 构造方法
     */
    public ClientBiz() {
        this.clientNetwork = new ClientNetwork();
        this.sender = new MessageSender();
        this.receiver = new MessageReceiver();
        this.sendBuffer = new MessageBuffer(100, "ClientSendBuffer");
        this.distributor = new MessageDistributor();
        this.running = false;
        this.sentMessageCount = 0;
        this.receivedMessageCount = 0;

        // 创建心跳管理器（如果启用）
        ClientConfig config = ClientConfig.getInstance();
        if (config.isEnableHeartbeat()) {
            this.heartbeatManager = new HeartbeatManager();
        }
    }

    /**
     * 构造方法（指定服务端地址）
     * 
     * @param serverIp   服务端IP
     * @param serverPort 服务端端口
     */
    public ClientBiz(String serverIp, int serverPort) {
        this();
        this.clientNetwork = new ClientNetwork(serverIp, serverPort);
    }

    /**
     * 连接到服务端
     * 
     * @return true表示连接成功，false表示连接失败
     */
    public boolean connect() {
        if (running) {
            LogUtil.warn("客户端已经连接");
            return true;
        }

        // 连接到服务端
        if (!clientNetwork.connect()) {
            LogUtil.error("连接服务端失败");
            return false;
        }

        try {
            this.socket = clientNetwork.getSocket();
            LogUtil.info("连接服务端成功");
            return true;
        } catch (CommException e) {
            LogUtil.error("获取Socket失败", e);
            return false;
        }
    }

    /**
     * 登录
     * 
     * @param clientId 客户端ID
     * @return true表示登录成功，false表示登录失败
     */
    public boolean login(String clientId) {
        if (clientId == null || clientId.trim().isEmpty()) {
            LogUtil.error("客户端ID不能为空");
            return false;
        }

        if (socket == null || !clientNetwork.isConnected()) {
            LogUtil.error("未连接到服务端，请先连接");
            return false;
        }

        this.clientId = clientId;

        // 发送登录消息
        Message loginMsg = new Message(clientId, null, null, MessageType.LOGIN);
        boolean success = sender.send(socket, loginMsg);

        if (!success) {
            LogUtil.error("发送登录消息失败");
            return false;
        }

        // 启动业务层
        start();

        LogUtil.info("登录成功: " + clientId);
        return true;
    }

    /**
     * 启动业务层
     */
    private void start() {
        if (running) {
            return;
        }

        running = true;

        // 启动接收线程
        startReceiveThread();

        // 启动发送线程
        startSendThread();

        // 启动心跳（如果启用）
        if (heartbeatManager != null) {
            heartbeatManager.setHeartbeatListener(new HeartbeatManager.HeartbeatListener() {
                @Override
                public void onHeartbeatSent(String clientId) {
                    LogUtil.debug("心跳已发送");
                }

                @Override
                public void onHeartbeatTimeout(String clientId) {
                    LogUtil.warn("心跳超时，连接可能已断开");
                    // 尝试重连
                    reconnect();
                }
            });
            heartbeatManager.startHeartbeat(socket, clientId);
        }

        LogUtil.info("客户端业务层已启动");
    }

    /**
     * 启动接收线程
     * 持续接收服务端消息并分发处理
     */
    private void startReceiveThread() {
        receiveThread = new Thread(() -> {
            while (running) {
                try {
                    // 接收消息
                    Message message = receiver.receive(socket);
                    receivedMessageCount++;

                    // 分发消息
                    distributor.distribute(message);

                    LogUtil.debug("收到消息: " + message.getType() + " from " + message.getSendId());
                } catch (CommException e) {
                    if (running) {
                        LogUtil.error("接收消息失败", e);
                    } else {
                        // 正常关闭时的异常，不输出错误日志
                        LogUtil.debug("接收线程正常退出");
                    }
                    break;
                }
            }

            // 接收线程结束，断开连接
            if (running) {
                disconnect();
            }
        }, "ClientReceiveThread");

        receiveThread.setDaemon(true); // 设置为守护线程
        receiveThread.start();
        LogUtil.info("接收线程已启动");
    }

    /**
     * 启动发送线程
     * 从发送缓冲区取出消息并发送
     */
    private void startSendThread() {
        sendThread = new Thread(() -> {
            while (running) {
                try {
                    // 从缓冲区取出消息（阻塞）
                    Message message = sendBuffer.take();

                    // 发送消息
                    boolean success = sender.send(socket, message);
                    if (success) {
                        sentMessageCount++;
                        LogUtil.debug("消息已发送: " + message.getType());
                    } else {
                        LogUtil.warn("消息发送失败: " + message.getType());
                    }
                } catch (InterruptedException e) {
                    if (running) {
                        LogUtil.warn("发送线程被中断");
                    }
                    break;
                }
            }
        }, "ClientSendThread");

        sendThread.setDaemon(true); // 设置为守护线程
        sendThread.start();
        LogUtil.info("发送线程已启动");
    }

    /**
     * 发送单播消息
     * 
     * @param targetId 目标客户端ID
     * @param content  消息内容
     * @return true表示成功放入发送缓冲区，false表示失败
     */
    public boolean sendMessage(String targetId, String content) {
        if (!running) {
            LogUtil.error("客户端未运行，无法发送消息");
            return false;
        }

        if (targetId == null || targetId.trim().isEmpty()) {
            LogUtil.error("目标客户端ID不能为空");
            return false;
        }

        if (content == null || content.trim().isEmpty()) {
            LogUtil.error("消息内容不能为空");
            return false;
        }

        // 创建消息
        Message message = new Message(clientId, targetId, content, MessageType.UNICAST);

        // 放入发送缓冲区
        try {
            return sendBuffer.offer(message, 5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            LogUtil.error("放入发送缓冲区被中断", e);
            return false;
        }
    }

    /**
     * 发送广播消息
     * 
     * @param content 消息内容
     * @return true表示成功放入发送缓冲区，false表示失败
     */
    public boolean broadcastMessage(String content) {
        if (!running) {
            LogUtil.error("客户端未运行，无法发送消息");
            return false;
        }

        if (content == null || content.trim().isEmpty()) {
            LogUtil.error("消息内容不能为空");
            return false;
        }

        // 创建广播消息
        Message message = new Message(clientId, null, content, MessageType.BROADCAST);

        // 放入发送缓冲区
        try {
            return sendBuffer.offer(message, 5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            LogUtil.error("放入发送缓冲区被中断", e);
            return false;
        }
    }

    /**
     * 登出
     * 
     * @return true表示登出成功，false表示登出失败
     */
    public boolean logout() {
        if (!running) {
            LogUtil.warn("客户端未运行");
            return false;
        }

        // 发送登出消息
        Message logoutMsg = new Message(clientId, null, null, MessageType.LOGOUT);
        boolean success = sender.send(socket, logoutMsg);

        if (success) {
            LogUtil.info("登出成功: " + clientId);
        } else {
            LogUtil.error("发送登出消息失败");
        }

        // 断开连接
        disconnect();

        return success;
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        if (!running) {
            return;
        }

        // 先设置运行标志为false，避免接收线程报错
        running = false;

        LogUtil.info("断开连接: " + clientId);

        // 停止心跳
        if (heartbeatManager != null) {
            heartbeatManager.stopHeartbeat();
        }

        // 清空发送缓冲区
        if (sendBuffer != null) {
            sendBuffer.clear();
        }

        // 中断线程
        if (receiveThread != null && receiveThread.isAlive()) {
            receiveThread.interrupt();
        }
        if (sendThread != null && sendThread.isAlive()) {
            sendThread.interrupt();
        }

        // 断开网络连接
        if (clientNetwork != null) {
            clientNetwork.disconnect();
        }
    }

    /**
     * 重连
     * 
     * @return true表示重连成功，false表示重连失败
     */
    public boolean reconnect() {
        LogUtil.info("尝试重连...");

        // 先断开
        disconnect();

        // 等待一段时间
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            LogUtil.warn("重连等待被中断");
        }

        // 重新连接
        if (!connect()) {
            LogUtil.error("重连失败：无法连接到服务端");
            return false;
        }

        // 重新登录
        if (!login(clientId)) {
            LogUtil.error("重连失败：登录失败");
            return false;
        }

        LogUtil.info("重连成功");
        return true;
    }

    /**
     * 获取客户端ID
     * 
     * @return 客户端ID
     */
    public String getClientId() {
        return clientId;
    }

    /**
     * 检查是否正在运行
     * 
     * @return true表示正在运行，false表示未运行
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * 检查是否已连接
     * 
     * @return true表示已连接，false表示未连接
     */
    public boolean isConnected() {
        return clientNetwork != null && clientNetwork.isConnected();
    }

    /**
     * 获取已发送消息数
     * 
     * @return 已发送消息数
     */
    public int getSentMessageCount() {
        return sentMessageCount;
    }

    /**
     * 获取已接收消息数
     * 
     * @return 已接收消息数
     */
    public int getReceivedMessageCount() {
        return receivedMessageCount;
    }

    /**
     * 获取发送缓冲区状态
     * 
     * @return 缓冲区状态字符串
     */
    public String getBufferStatus() {
        return sendBuffer.getStatus();
    }

    /**
     * 获取客户端统计信息
     * 
     * @return 统计信息字符串
     */
    public String getStatistics() {
        StringBuilder stats = new StringBuilder();
        stats.append("=== 客户端统计信息 ===\n");
        stats.append("客户端ID: ").append(clientId).append("\n");
        stats.append("运行状态: ").append(running ? "运行中" : "已停止").append("\n");
        stats.append("连接状态: ").append(isConnected() ? "已连接" : "未连接").append("\n");
        stats.append("已发送消息: ").append(sentMessageCount).append(" 条\n");
        stats.append("已接收消息: ").append(receivedMessageCount).append(" 条\n");
        stats.append("发送缓冲区: ").append(sendBuffer.getStatus()).append("\n");

        if (heartbeatManager != null && heartbeatManager.isRunning()) {
            stats.append("心跳状态: 运行中\n");
            stats.append("最后心跳: ").append(heartbeatManager.getTimeSinceLastHeartbeat() / 1000).append(" 秒前");
        } else {
            stats.append("心跳状态: 未启用");
        }

        return stats.toString();
    }

    /**
     * 设置消息监听器
     * 
     * @param listener 消息监听器
     */
    public void setMessageListener(MessageDistributor.MessageListener listener) {
        if (distributor != null) {
            distributor.setMessageListener(listener);
        }
    }
}
