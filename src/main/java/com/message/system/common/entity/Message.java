package com.message.system.common.entity;

import com.message.system.common.constant.MessageType;
import java.io.Serializable;
import java.util.UUID;

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private String messageId; // 消息唯一标识
    private String sendId; // 发送方客户端ID
    private String receiveId; // 接收方客户端ID（广播时为null）
    private String content; // 消息内容
    private MessageType type; // 消息类型
    private long timestamp; // 消息发送时间戳
    private boolean isRead; // 消息是否已读

    public Message() {
    }

    /**
     * 核心参数构造方法
     * 自动生成消息ID和时间戳
     * 
     * @param sendId    发送方ID
     * @param receiveId 接收方ID（广播时传null）
     * @param content   消息内容
     * @param type      消息类型
     */
    public Message(String sendId, String receiveId, String content, MessageType type) {
        this.messageId = UUID.randomUUID().toString();
        this.sendId = sendId;
        this.receiveId = receiveId;
        this.content = content;
        this.type = type;
        this.timestamp = System.currentTimeMillis();
        this.isRead = false;
    }

    public Message(String messageId, String sendId, String receiveId, String content,
            MessageType type, long timestamp, boolean isRead) {
        this.messageId = messageId;
        this.sendId = sendId;
        this.receiveId = receiveId;
        this.content = content;
        this.type = type;
        this.timestamp = timestamp;
        this.isRead = isRead;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getSendId() {
        return sendId;
    }

    public void setSendId(String sendId) {
        this.sendId = sendId;
    }

    public String getReceiveId() {
        return receiveId;
    }

    public void setReceiveId(String receiveId) {
        this.receiveId = receiveId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    @Override
    public String toString() {
        return "Message{" +
                "messageId='" + messageId + '\'' +
                ", sendId='" + sendId + '\'' +
                ", receiveId='" + receiveId + '\'' +
                ", content='" + content + '\'' +
                ", type=" + type +
                ", timestamp=" + timestamp +
                ", isRead=" + isRead +
                '}';
    }
}
