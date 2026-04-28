package com.message.system.communication.codec;

import com.message.system.common.entity.Message;
import com.message.system.common.exception.CommException;
import com.message.system.util.LogUtil;

import java.io.*;

/**
 * 消息编解码类
 * 负责Message对象与字节流之间的转换
 * 使用Java对象序列化机制实现
 * 体现操作系统进程间通信的消息解析与封装原理
 */
public class MessageCoder {

    /**
     * 私有构造方法，防止实例化
     * 所有方法都是静态方法
     */
    private MessageCoder() {
    }

    /**
     * 将Message对象编码为字节数组
     * 使用对象序列化将Message转换为字节流
     * 
     * @param message 要编码的消息对象
     * @return 编码后的字节数组
     * @throws CommException 编码失败时抛出
     */
    public static byte[] encode(Message message) throws CommException {
        if (message == null) {
            throw new CommException("ENCODE_ERROR", "消息对象为null，无法编码");
        }

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ObjectOutputStream oos = new ObjectOutputStream(baos)) {

            // 将Message对象序列化到字节数组输出流
            oos.writeObject(message);
            oos.flush();

            byte[] data = baos.toByteArray();
            LogUtil.debug("消息编码成功，大小: " + data.length + " 字节");
            return data;

        } catch (IOException e) {
            String errorMsg = "消息编码失败: " + e.getMessage();
            LogUtil.error(errorMsg, e);
            throw new CommException("ENCODE_ERROR", errorMsg);
        }
    }

    /**
     * 将字节数组解码为Message对象
     * 使用对象反序列化将字节流转换为Message
     * 
     * @param data 要解码的字节数组
     * @return 解码后的消息对象
     * @throws CommException 解码失败时抛出
     */
    public static Message decode(byte[] data) throws CommException {
        if (data == null || data.length == 0) {
            throw new CommException("DECODE_ERROR", "字节数组为空，无法解码");
        }

        try (ByteArrayInputStream bais = new ByteArrayInputStream(data);
                ObjectInputStream ois = new ObjectInputStream(bais)) {

            // 从字节数组输入流反序列化Message对象
            Object obj = ois.readObject();

            if (!(obj instanceof Message)) {
                throw new CommException("DECODE_ERROR", "解码的对象不是Message类型");
            }

            Message message = (Message) obj;
            LogUtil.debug("消息解码成功，类型: " + message.getType());
            return message;

        } catch (IOException e) {
            String errorMsg = "消息解码失败(IO异常): " + e.getMessage();
            LogUtil.error(errorMsg, e);
            throw new CommException("DECODE_ERROR", errorMsg);
        } catch (ClassNotFoundException e) {
            String errorMsg = "消息解码失败(类未找到): " + e.getMessage();
            LogUtil.error(errorMsg, e);
            throw new CommException("DECODE_ERROR", errorMsg);
        }
    }

    /**
     * 将Message对象编码并写入输出流
     * 直接将Message序列化到输出流，适用于网络传输
     * 
     * @param message      要编码的消息对象
     * @param outputStream 输出流
     * @throws CommException 编码或写入失败时抛出
     */
    public static void encodeToStream(Message message, OutputStream outputStream) throws CommException {
        if (message == null) {
            throw new CommException("ENCODE_ERROR", "消息对象为null，无法编码");
        }
        if (outputStream == null) {
            throw new CommException("ENCODE_ERROR", "输出流为null");
        }

        try {
            ObjectOutputStream oos = new ObjectOutputStream(outputStream);

            // 将Message对象序列化到输出流
            oos.writeObject(message);
            oos.flush();

            LogUtil.debug("消息已编码并写入输出流，类型: " + message.getType());

        } catch (IOException e) {
            String errorMsg = "消息编码到输出流失败: " + e.getMessage();
            LogUtil.error(errorMsg, e);
            throw new CommException("ENCODE_ERROR", errorMsg);
        }
    }

    /**
     * 从输入流读取并解码为Message对象
     * 直接从输入流反序列化Message，适用于网络传输
     * 
     * @param inputStream 输入流
     * @return 解码后的消息对象
     * @throws CommException 读取或解码失败时抛出
     */
    public static Message decodeFromStream(InputStream inputStream) throws CommException {
        if (inputStream == null) {
            throw new CommException("DECODE_ERROR", "输入流为null");
        }

        try {
            ObjectInputStream ois = new ObjectInputStream(inputStream);

            // 从输入流反序列化Message对象
            Object obj = ois.readObject();

            if (!(obj instanceof Message)) {
                throw new CommException("DECODE_ERROR", "解码的对象不是Message类型");
            }

            Message message = (Message) obj;
            LogUtil.debug("从输入流解码消息成功，类型: " + message.getType());
            return message;

        } catch (IOException e) {
            String errorMsg = "从输入流解码消息失败(IO异常): " +
                    (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            // 如果是连接关闭导致的异常，不输出错误日志
            if (e.getMessage() == null ||
                    e.getMessage().contains("Socket closed") ||
                    e.getMessage().contains("Connection reset") ||
                    e.getMessage().contains("Connection closed") ||
                    e instanceof java.io.EOFException) {
                throw new CommException("SOCKET_CLOSED", "连接已关闭");
            }
            LogUtil.error(errorMsg, e);
            throw new CommException("DECODE_ERROR", errorMsg);
        } catch (ClassNotFoundException e) {
            String errorMsg = "从输入流解码消息失败(类未找到): " + e.getMessage();
            LogUtil.error(errorMsg, e);
            throw new CommException("DECODE_ERROR", errorMsg);
        }
    }

    /**
     * 验证消息对象是否可以被序列化
     * 
     * @param message 要验证的消息对象
     * @return true表示可以序列化，false表示不可以
     */
    public static boolean isSerializable(Message message) {
        if (message == null) {
            return false;
        }

        try {
            // 尝试编码
            encode(message);
            return true;
        } catch (CommException e) {
            LogUtil.warn("消息对象不可序列化: " + e.getErrorMsg());
            return false;
        }
    }

    /**
     * 获取编码后的消息大小（字节数）
     * 
     * @param message 消息对象
     * @return 编码后的字节数，失败返回-1
     */
    public static int getEncodedSize(Message message) {
        try {
            byte[] data = encode(message);
            return data.length;
        } catch (CommException e) {
            LogUtil.error("获取编码大小失败", e);
            return -1;
        }
    }
}
