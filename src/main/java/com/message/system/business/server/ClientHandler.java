package com.message.system.business.server;

import com.message.system.common.constant.MessageType;
import com.message.system.common.entity.Message;
import com.message.system.common.exception.CommException;
import com.message.system.communication.buffer.MessageBuffer;
import com.message.system.communication.heartbeat.HeartbeatManager;
import com.message.system.communication.receiver.MessageReceiver;
import com.message.system.communication.sender.MessageSender;
import com.message.system.util.LogUtil;

import java.net.Socket;

/**
 * 客户端处理器类 - 核心组件
 * 
 * 【操作系统核心概念体现】
 * 1. 多线程并发：每个ClientHandler管理2个独立线程（接收线程、发送线程）
 * 2. 生产者-消费者模式：业务线程生产消息 → 阻塞队列 → 发送线程消费消息
 * 3. 阻塞队列（MessageBuffer）：线程间通信的缓冲区，实现解耦和流量控制
 * 4. Socket连接管理：每个ClientHandler独占一个Socket连接（TCP连接）
 * 5. 资源管理：线程生命周期管理、Socket资源释放
 * 
 * 【架构设计】
 * - 每个客户端连接对应一个ClientHandler实例
 * - 每个ClientHandler拥有独立的：Socket、接收线程、发送线程、阻塞队列
 * - 接收线程：阻塞等待Socket数据 → 解码成Message → 交给业务层处理
 * - 发送线程：阻塞等待队列数据 → 从队列取出Message → 编码后通过Socket发送
 * 
 * 【消息流向】
 * 接收方向：客户端 → Socket → 接收线程（阻塞I/O）→ 业务层
 * 发送方向：业务层 → 阻塞队列（生产者）→ 发送线程（消费者）→ Socket → 客户端
 */
public class ClientHandler {

    private String clientId;

    // Socket
    private Socket socket;

    private ServerBiz serverBiz;

    // 【多线程】两个独立线程：接收线程负责读取Socket数据，发送线程负责发送队列数据
    private Thread receiveThread;
    private Thread sendThread;

    private MessageSender sender;
    private MessageReceiver receiver;

    // 阻塞队列
    // 容量100，队列满时生产者阻塞，队列空时消费者阻塞
    private MessageBuffer sendBuffer;

    // 【线程安全】volatile保证多线程间的可见性，用于控制线程运行状态
    private volatile boolean running;

    private HeartbeatManager heartbeatManager;
    private long lastHeartbeatTime;
    private long connectTime;

    private int sentMessageCount;
    private int receivedMessageCount;

    public ClientHandler(Socket socket, ServerBiz serverBiz) {
        this.socket = socket;
        this.serverBiz = serverBiz;
        this.sender = new MessageSender();
        this.receiver = new MessageReceiver();
        this.sendBuffer = new MessageBuffer(100, "SendBuffer");
        this.running = false;
        this.lastHeartbeatTime = System.currentTimeMillis();
        this.connectTime = System.currentTimeMillis();
        this.sentMessageCount = 0;
        this.receivedMessageCount = 0;
    }

    /**
     * 启动处理器
     */
    public void start() {
        running = true;

        // 等待登录消息
        try {
            Message loginMsg = receiver.receive(socket);
            if (loginMsg.getType() == MessageType.LOGIN) {
                this.clientId = loginMsg.getSendId();

                // 处理登录
                boolean success = serverBiz.handleLogin(clientId, this);
                if (!success) {
                    disconnect();
                    return;
                }

                // 启动接收线程
                startReceiveThread();

                // 启动发送线程
                startSendThread();
            }
        } catch (CommException e) {
            LogUtil.error("等待登录消息失败", e);
            disconnect();
        }
    }

    /**
     * 启动发送线程 - 消费者线程
     * 
     * 【生产者-消费者模式】
     * - 角色：消费者（从阻塞队列取出消息）
     * - 生产者：业务线程调用sendMessage()放入消息
     * 
     * 【线程状态转换】
     * 1. 运行态：执行while循环
     * 2. 阻塞态：调用sendBuffer.take()时，如果队列为空，线程进入阻塞态
     * 3. 就绪态：队列有数据时，操作系统唤醒线程，进入就绪态等待CPU调度
     * 4. 运行态：获得CPU时间片，继续执行，取出消息并发送
     * 
     * 【阻塞队列优势】
     * - 解耦：业务线程和发送线程独立运行，互不影响
     * - 缓冲：队列可以暂存消息，避免业务线程等待网络I/O
     * - 流量控制：队列满时自动阻塞生产者，防止内存溢出
     */
    private void startSendThread() {
        sendThread = new Thread(() -> {
            while (running) {
                try {
                    // 【阻塞操作】从缓冲区取出消息
                    // 如果队列为空，线程进入阻塞态，等待生产者放入数据
                    Message message = sendBuffer.take();

                    // 【网络I/O】通过Socket发送消息（编码后的二进制数据）
                    boolean success = sender.send(socket, message);
                    if (success) {
                        sentMessageCount++;
                        LogUtil.debug("消息已发送: " + clientId + " [" + message.getType() + "]");
                    }
                } catch (InterruptedException e) {
                    // 线程被中断（通常是disconnect()调用时）
                    if (running) {
                        LogUtil.warn("发送线程被中断: " + clientId);
                    }
                    break;
                }
            }
        }, "SendThread-" + clientId);

        sendThread.start();
    }

    /**
     * 启动接收线程
     * 
     * 【阻塞I/O模型】
     * - Socket设置为阻塞模式（setSoTimeout(0)）
     * - 调用receiver.receive(socket)时，如果没有数据到达，线程进入阻塞态
     * 
     * 【线程状态转换】
     * 1. 运行态：执行while循环
     * 2. 阻塞态：调用socket.getInputStream().read()时，如果没有数据，线程进入阻塞态
     * - 此时线程不占用CPU资源，由操作系统管理
     * - 线程在等待队列中等待网络数据到达
     * 3. 就绪态：网络数据到达时，操作系统唤醒线程，进入就绪态
     * 4. 运行态：获得CPU时间片后，继续执行，读取并处理数据
     * 
     * 【与发送线程的区别】
     * - 接收线程：阻塞在Socket I/O上（等待网络数据）
     * - 发送线程：阻塞在阻塞队列上（等待业务数据）
     * - 两个线程独立运行，互不干扰，实现全双工通信
     */
    private void startReceiveThread() {
        receiveThread = new Thread(() -> {
            while (running) {
                try {
                    // 【阻塞I/O】从Socket读取数据并解码成Message对象
                    // 如果没有数据到达，线程进入阻塞态，等待网络数据
                    Message message = receiver.receive(socket);
                    receivedMessageCount++;

                    // 交给业务层处理（业务层可能会调用其他ClientHandler的sendMessage）
                    serverBiz.handleMessage(message);
                } catch (CommException e) {
                    if (running) {
                        LogUtil.error("接收消息失败: " + clientId, e);
                    }
                    break;
                }
            }
            // 接收线程退出时自动断开连接
            disconnect();
        }, "ReceiveThread-" + clientId);

        receiveThread.start();
    }

    /**
     * 发送消息（放入发送缓冲区）- 生产者操作
     * 
     * 【生产者-消费者模式】
     * - 角色：生产者（业务线程调用此方法，将消息放入阻塞队列）
     * - 消费者：发送线程从队列取出消息并发送
     * 
     * 【消息流向】
     * 1. 客户端A发送消息给客户端B
     * 2. 服务端接收线程A接收到消息
     * 3. 业务层路由消息，调用ClientHandlerB.sendMessage()
     * 4. 消息放入ClientHandlerB的阻塞队列（本方法）
     * 5. ClientHandlerB的发送线程从队列取出消息
     * 6. 通过Socket发送给客户端B
     * 
     * 【阻塞队列的作用】
     * - 如果队列满（100条消息），offer()会等待最多5秒
     * - 如果队列有空间，立即放入并返回，业务线程不会被阻塞
     * - 发送线程独立处理发送，业务线程可以继续处理其他消息
     * 
     * @param message 消息对象
     * @return true表示成功放入缓冲区，false表示失败
     */
    public boolean sendMessage(Message message) {
        if (!running || message == null) {
            return false;
        }

        try {
            // 【生产者操作】放入发送缓冲区（带超时，避免无限等待）
            // 如果队列满，最多等待5秒，超时返回false
            return sendBuffer.offer(message, 5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            LogUtil.error("放入发送缓冲区被中断", e);
            return false;
        }
    }

    /**
     * 断开连接 - 资源清理
     * 
     * 【资源管理】
     * 操作系统资源需要显式释放，避免资源泄漏：
     * 1. 线程资源：设置running=false，通知两个线程退出循环
     * 2. 网络资源：关闭Socket，释放TCP连接和端口
     * 3. 内存资源：清空阻塞队列，释放消息对象
     * 
     * 【线程退出机制】
     * - 接收线程：阻塞在socket.read()上，关闭Socket后会抛出异常，线程退出
     * - 发送线程：阻塞在队列take()上，清空队列后会继续循环，检查running=false后退出
     * - 两个线程都不是守护线程，但会自动退出，不会阻止JVM关闭
     * 
     * 【为什么不用守护线程】
     * - 守护线程会在主线程退出时强制终止，可能导致消息丢失
     * - 普通线程可以优雅退出，确保资源正确释放
     */
    public void disconnect() {
        if (!running) {
            return;
        }

        // 【线程控制】设置标志位，通知两个线程退出
        running = false;

        LogUtil.info("断开客户端连接: " + clientId);

        // 停止心跳
        if (heartbeatManager != null) {
            heartbeatManager.stopHeartbeat();
        }

        // 【内存资源】清空发送缓冲区，释放未发送的消息
        if (sendBuffer != null) {
            sendBuffer.clear();
        }

        // 【网络资源】关闭Socket，释放TCP连接
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close(); // 会导致接收线程的read()抛出异常，线程退出
            }
        } catch (Exception e) {
            LogUtil.error("关闭Socket失败", e);
        }

        // 通知业务层处理登出
        if (clientId != null) {
            serverBiz.handleLogout(clientId);
        }
    }

    /**
     * 更新心跳时间
     */
    public void updateHeartbeatTime() {
        this.lastHeartbeatTime = System.currentTimeMillis();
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
     * 获取连接时长(ms)
     * 
     * @return 连接时长
     */
    public long getConnectDuration() {
        return System.currentTimeMillis() - connectTime;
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
     * 获取Socket
     */
    public Socket getSocket() {
        return socket;
    }

    /**
     * 获取客户端ID
     */
    public String getClientId() {
        return clientId;
    }

    /**
     * 检查是否正在运行
     * 
     * @return true表示正在运行，false表示已停止
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * 获取客户端详细信息
     * 
     * @return 客户端信息字符串
     */
    public String getClientInfo() {
        StringBuilder info = new StringBuilder();
        info.append("客户端ID: ").append(clientId).append("\n");
        info.append("连接时长: ").append(getConnectDuration() / 1000).append(" 秒\n");
        info.append("已发送: ").append(sentMessageCount).append(" 条\n");
        info.append("已接收: ").append(receivedMessageCount).append(" 条\n");
        info.append("发送缓冲区: ").append(sendBuffer.getStatus()).append("\n");
        info.append("最后心跳: ").append(getTimeSinceLastHeartbeat() / 1000).append(" 秒前");
        return info.toString();
    }
}
