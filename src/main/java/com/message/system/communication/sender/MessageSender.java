package com.message.system.communication.sender;

import com.message.system.common.entity.Message;
import com.message.system.common.exception.CommException;
import com.message.system.communication.codec.MessageCoder;
import com.message.system.config.SystemConfig;
import com.message.system.util.LogUtil;
import com.message.system.util.ThreadUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;

/**
 * 消息发送类
 * 提供统一的消息发送接口
 * 封装消息编码和发送逻辑，实现消息重发机制
 * 体现操作系统的I/O写操作和可靠传输协议
 */
public class MessageSender {

    private int maxRetryTimes; // 最大重试次数

    /**
     * 构造方法
     * 从配置中读取最大重试次数
     */
    public MessageSender() {
        this.maxRetryTimes = SystemConfig.getInstance().getMaxRetryTimes();
    }

    /**
     * 构造方法（指定重试次数）
     * 
     * @param maxRetryTimes 最大重试次数
     */
    public MessageSender(int maxRetryTimes) {
        this.maxRetryTimes = maxRetryTimes;
    }

    /**
     * 发送消息（不重试）
     * 将消息编码后通过Socket发送
     * 
     * @param socket  Socket连接
     * @param message 要发送的消息
     * @return true表示发送成功，false表示发送失败
     */
    public boolean send(Socket socket, Message message) {
        if (socket == null || message == null) {
            LogUtil.warn("发送消息失败：socket或message为null");
            return false;
        }

        // 检查Socket是否有效
        if (socket.isClosed() || !socket.isConnected()) {
            LogUtil.warn("发送消息失败：Socket未连接或已关闭");
            return false;
        }

        try {
            return doSend(socket, message);
        } catch (CommException e) {
            LogUtil.error("发送消息失败: " + e.getErrorMsg());
            return false;
        }
    }

    /**
     * 发送消息（带重试）
     * 发送失败时自动重试，重试间隔递增
     * 
     * @param socket  Socket连接
     * @param message 要发送的消息
     * @return true表示发送成功，false表示发送失败
     */
    public boolean sendWithRetry(Socket socket, Message message) {
        return sendWithRetry(socket, message, maxRetryTimes);
    }

    /**
     * 发送消息（指定重试次数）
     * 
     * @param socket     Socket连接
     * @param message    要发送的消息
     * @param retryTimes 重试次数
     * @return true表示发送成功，false表示发送失败
     */
    public boolean sendWithRetry(Socket socket, Message message, int retryTimes) {
        if (socket == null || message == null) {
            LogUtil.warn("发送消息失败：socket或message为null");
            return false;
        }

        int attempt = 0;
        while (attempt <= retryTimes) {
            try {
                if (doSend(socket, message)) {
                    if (attempt > 0) {
                        LogUtil.info("消息发送成功（重试 " + attempt + " 次后）");
                    }
                    return true;
                }
            } catch (CommException e) {
                attempt++;
                if (attempt <= retryTimes) {
                    int delay = attempt * 500; // 重试间隔递增：500ms, 1000ms, 1500ms...
                    LogUtil.warn("发送消息失败，" + delay + "ms 后重试 (第 " + attempt + " 次)");
                    ThreadUtil.sleep(delay);
                } else {
                    LogUtil.error("发送消息失败，已达到最大重试次数: " + retryTimes);
                }
            }
        }

        return false;
    }

    /**
     * 执行实际的发送操作
     * 
     * @param socket  Socket连接
     * @param message 要发送的消息
     * @return true表示发送成功
     * @throws CommException 发送失败时抛出
     */
    private boolean doSend(Socket socket, Message message) throws CommException {
        try {
            // 获取输出流
            OutputStream outputStream = socket.getOutputStream();

            // 编码并发送消息
            MessageCoder.encodeToStream(message, outputStream);

            // 刷新输出流，确保数据发送
            outputStream.flush();

            LogUtil.debug("消息发送成功: " + message.getMessageId() +
                    " [" + message.getType() + "]");
            return true;

        } catch (IOException e) {
            String errorMsg = "发送消息时发生IO异常: " + e.getMessage();
            throw new CommException("SEND_ERROR", errorMsg);
        } catch (CommException e) {
            // 编码异常
            throw e;
        }
    }

    /**
     * 批量发送消息
     * 
     * @param socket   Socket连接
     * @param messages 消息数组
     * @return 成功发送的消息数量
     */
    public int sendBatch(Socket socket, Message[] messages) {
        if (socket == null || messages == null || messages.length == 0) {
            LogUtil.warn("批量发送失败：参数无效");
            return 0;
        }

        int successCount = 0;
        for (Message message : messages) {
            if (send(socket, message)) {
                successCount++;
            }
        }

        LogUtil.info("批量发送完成: 成功 " + successCount + "/" + messages.length);
        return successCount;
    }

    /**
     * 发送消息并等待确认
     * 发送后等待接收方的ACK确认消息
     * 
     * @param socket  Socket连接
     * @param message 要发送的消息
     * @param timeout 等待超时时间(ms)
     * @return true表示发送成功且收到确认，false表示失败
     */
    public boolean sendWithAck(Socket socket, Message message, int timeout) {
        // 发送消息
        if (!send(socket, message)) {
            return false;
        }

        // TODO: 等待ACK确认消息（需要配合MessageReceiver实现）
        // 这里暂时返回true，实际应该等待接收ACK消息
        LogUtil.debug("消息已发送，等待ACK确认...");
        return true;
    }

    /**
     * 检查Socket是否可以发送消息
     * 
     * @param socket Socket连接
     * @return true表示可以发送，false表示不可以
     */
    public boolean canSend(Socket socket) {
        if (socket == null) {
            return false;
        }
        return socket.isConnected() && !socket.isClosed() && !socket.isOutputShutdown();
    }

    /**
     * 获取最大重试次数
     * 
     * @return 最大重试次数
     */
    public int getMaxRetryTimes() {
        return maxRetryTimes;
    }

    /**
     * 设置最大重试次数
     * 
     * @param maxRetryTimes 最大重试次数
     */
    public void setMaxRetryTimes(int maxRetryTimes) {
        this.maxRetryTimes = maxRetryTimes;
    }
}
