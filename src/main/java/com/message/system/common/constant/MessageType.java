package com.message.system.common.constant;

/**
 * 消息类型枚举
 * 定义系统支持的所有消息类型
 */
public enum MessageType {
    /**
     * 登录消息
     */
    LOGIN,

    /**
     * 登出消息
     */
    LOGOUT,

    /**
     * 单播消息（点对点）
     */
    UNICAST,

    /**
     * 广播消息（发送给所有在线用户）
     */
    BROADCAST,

    /**
     * 心跳消息（检测连接状态）
     */
    HEARTBEAT,

    /**
     * 确认消息（ACK）
     */
    ACK,

    /**
     * 系统消息（服务端发送的提示信息）
     */
    SYSTEM
}
