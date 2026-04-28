package com.message.system.communication.receiver;

import com.message.system.common.entity.Message;
import com.message.system.common.exception.CommException;
import com.message.system.communication.codec.MessageCoder;
import com.message.system.util.LogUtil;

import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;

/**
 * 消息接收类
 * 提供统一的消息接收接口
 * 封装消息接收和解码逻辑，处理接收阻塞和超时
 * 体现操作系统的I/O读操作和阻塞I/O机制
 */
public class MessageReceiver {

    /**
     * 构造方法
     */
    public MessageReceiver() {
    }

    /**
     * 接收消息（阻塞）
     * 从Socket读取消息，会一直阻塞直到收到完整消息
     * 
     * @param socket Socket连接
     * @return 接收到的消息对象
     * @throws CommException 接收失败时抛出
     */
    public Message receive(Socket socket) throws CommException {
        if (socket == null) {
            throw new CommException("RECEIVE_ERROR", "Socket为null");
        }

        // 检查Socket是否有效
        if (socket.isClosed() || !socket.isConnected()) {
            throw new CommException("RECEIVE_ERROR", "Socket未连接或已关闭");
        }

        return doReceive(socket);
    }

    /**
     * 接收消息（带超时）
     * 从Socket读取消息，超时后抛出异常
     * 
     * @param socket  Socket连接
     * @param timeout 超时时间(ms)，0表示无限等待
     * @return 接收到的消息对象
     * @throws CommException 接收失败或超时时抛出
     */
    public Message receiveWithTimeout(Socket socket, int timeout) throws CommException {
        if (socket == null) {
            throw new CommException("RECEIVE_ERROR", "Socket为null");
        }

        // 检查Socket是否有效
        if (socket.isClosed() || !socket.isConnected()) {
            throw new CommException("RECEIVE_ERROR", "Socket未连接或已关闭");
        }

        // 保存原来的超时设置
        int originalTimeout = 0;
        try {
            originalTimeout = socket.getSoTimeout();
            // 设置超时时间
            socket.setSoTimeout(timeout);

            Message message = doReceive(socket);

            // 恢复原来的超时设置
            socket.setSoTimeout(originalTimeout);

            return message;

        } catch (CommException e) {
            // 恢复原来的超时设置
            try {
                socket.setSoTimeout(originalTimeout);
            } catch (IOException ignored) {
            }
            throw e;
        } catch (IOException e) {
            throw new CommException("RECEIVE_ERROR", "设置超时时间失败: " + e.getMessage());
        }
    }

    /**
     * 执行实际的接收操作
     * 
     * @param socket Socket连接
     * @return 接收到的消息对象
     * @throws CommException 接收失败时抛出
     */
    private Message doReceive(Socket socket) throws CommException {
        try {
            // 获取输入流
            InputStream inputStream = socket.getInputStream();

            // 从输入流解码消息
            Message message = MessageCoder.decodeFromStream(inputStream);

            LogUtil.debug("消息接收成功: " + message.getMessageId() +
                    " [" + message.getType() + "]");
            return message;

        } catch (IOException e) {
            String errorMsg = "接收消息时发生IO异常: " + e.getMessage();
            // 如果是Socket关闭导致的异常，使用更友好的错误码
            if (e.getMessage() != null &&
                    (e.getMessage().contains("Socket closed") ||
                            e.getMessage().contains("Connection reset") ||
                            e.getMessage().contains("Connection closed"))) {
                throw new CommException("SOCKET_CLOSED", "连接已关闭");
            }
            throw new CommException("RECEIVE_ERROR", errorMsg);
        } catch (CommException e) {
            // 解码异常
            throw e;
        }
    }

    /**
     * 尝试接收消息（非阻塞）
     * 检查是否有可读数据，如果有则接收，否则立即返回null
     * 
     * @param socket Socket连接
     * @return 接收到的消息对象，没有消息返回null
     */
    public Message tryReceive(Socket socket) {
        try {
            // 设置1ms超时，实现非阻塞效果
            return receiveWithTimeout(socket, 1);
        } catch (CommException e) {
            // 超时或无数据
            return null;
        }
    }

    /**
     * 批量接收消息
     * 持续接收消息直到达到指定数量或超时
     * 
     * @param socket  Socket连接
     * @param count   要接收的消息数量
     * @param timeout 总超时时间(ms)
     * @return 接收到的消息数组
     * @throws CommException 接收失败时抛出
     */
    public Message[] receiveBatch(Socket socket, int count, int timeout) throws CommException {
        if (count <= 0) {
            throw new CommException("RECEIVE_ERROR", "接收数量必须大于0");
        }

        Message[] messages = new Message[count];
        long startTime = System.currentTimeMillis();
        int receivedCount = 0;

        while (receivedCount < count) {
            // 检查是否超时
            long elapsed = System.currentTimeMillis() - startTime;
            if (elapsed >= timeout) {
                LogUtil.warn("批量接收超时，已接收 " + receivedCount + "/" + count);
                break;
            }

            // 计算剩余超时时间
            int remainingTimeout = (int) (timeout - elapsed);

            try {
                messages[receivedCount] = receiveWithTimeout(socket, remainingTimeout);
                receivedCount++;
            } catch (CommException e) {
                if ("RECEIVE_TIMEOUT".equals(e.getErrorCode())) {
                    break;
                }
                throw e;
            }
        }

        // 返回实际接收到的消息
        Message[] result = new Message[receivedCount];
        System.arraycopy(messages, 0, result, 0, receivedCount);

        LogUtil.info("批量接收完成: " + receivedCount + "/" + count);
        return result;
    }

    /**
     * 检查Socket是否可以接收消息
     * 
     * @param socket Socket连接
     * @return true表示可以接收，false表示不可以
     */
    public boolean canReceive(Socket socket) {
        if (socket == null) {
            return false;
        }
        return socket.isConnected() && !socket.isClosed() && !socket.isInputShutdown();
    }

    /**
     * 检查是否有可读数据
     * 
     * @param socket Socket连接
     * @return true表示有数据可读，false表示没有
     */
    public boolean hasData(Socket socket) {
        if (!canReceive(socket)) {
            return false;
        }

        try {
            InputStream inputStream = socket.getInputStream();
            return inputStream.available() > 0;
        } catch (IOException e) {
            LogUtil.error("检查可读数据失败", e);
            return false;
        }
    }

    /**
     * 获取可读字节数
     * 
     * @param socket Socket连接
     * @return 可读字节数，失败返回-1
     */
    public int getAvailableBytes(Socket socket) {
        if (!canReceive(socket)) {
            return -1;
        }

        try {
            InputStream inputStream = socket.getInputStream();
            return inputStream.available();
        } catch (IOException e) {
            LogUtil.error("获取可读字节数失败", e);
            return -1;
        }
    }
}
