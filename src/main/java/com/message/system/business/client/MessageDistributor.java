package com.message.system.business.client;

import com.message.system.common.constant.MessageType;
import com.message.system.common.entity.Message;
import com.message.system.util.LogUtil;

/**
 * 消息分发器类
 * 根据消息类型分发到不同的处理逻辑
 * 支持自定义消息监听器，实现业务解耦
 */
public class MessageDistributor {

    private MessageListener listener; // 消息监听器

    /**
     * 构造方法
     */
    public MessageDistributor() {
        this.listener = null;
    }

    /**
     * 分发消息
     * 根据消息类型调用不同的处理方法
     * 
     * @param message 消息对象
     */
    public void distribute(Message message) {
        if (message == null) {
            LogUtil.warn("收到null消息，忽略");
            return;
        }

        MessageType type = message.getType();
        LogUtil.debug("分发消息: " + type + " from " + message.getSendId());

        // 根据消息类型分发
        switch (type) {
            case UNICAST:
                handleUnicastMessage(message);
                break;

            case BROADCAST:
                handleBroadcastMessage(message);
                break;

            case SYSTEM:
                handleSystemMessage(message);
                break;

            case ACK:
                handleAckMessage(message);
                break;

            case HEARTBEAT:
                handleHeartbeatMessage(message);
                break;

            case LOGIN:
            case LOGOUT:
                // 客户端不处理登录登出消息
                LogUtil.debug("忽略消息类型: " + type);
                break;

            default:
                LogUtil.warn("未知消息类型: " + type);
                break;
        }
    }

    /**
     * 处理单播消息
     * 
     * @param message 消息对象
     */
    private void handleUnicastMessage(Message message) {
        LogUtil.info("[单播消息] " + message.getSendId() + ": " + message.getContent());

        // 通知监听器
        if (listener != null) {
            listener.onUnicastMessage(message);
        }
    }

    /**
     * 处理广播消息
     * 
     * @param message 消息对象
     */
    private void handleBroadcastMessage(Message message) {
        LogUtil.info("[广播消息] " + message.getSendId() + ": " + message.getContent());

        // 通知监听器
        if (listener != null) {
            listener.onBroadcastMessage(message);
        }
    }

    /**
     * 处理系统消息
     * 
     * @param message 消息对象
     */
    private void handleSystemMessage(Message message) {
        LogUtil.info("[系统消息] " + message.getContent());

        // 通知监听器
        if (listener != null) {
            listener.onSystemMessage(message);
        }
    }

    /**
     * 处理确认消息
     * 
     * @param message 消息对象
     */
    private void handleAckMessage(Message message) {
        LogUtil.debug("[确认消息] " + message.getContent());

        // 通知监听器
        if (listener != null) {
            listener.onAckMessage(message);
        }
    }

    /**
     * 处理心跳消息
     * 
     * @param message 消息对象
     */
    private void handleHeartbeatMessage(Message message) {
        LogUtil.debug("[心跳消息] from " + message.getSendId());

        // 通知监听器
        if (listener != null) {
            listener.onHeartbeatMessage(message);
        }
    }

    /**
     * 设置消息监听器
     * 
     * @param listener 消息监听器
     */
    public void setMessageListener(MessageListener listener) {
        this.listener = listener;
        LogUtil.info("消息监听器已设置");
    }

    /**
     * 获取消息监听器
     * 
     * @return 消息监听器
     */
    public MessageListener getMessageListener() {
        return listener;
    }

    /**
     * 消息监听器接口
     * 应用层可以实现此接口来处理不同类型的消息
     */
    public interface MessageListener {
        /**
         * 收到单播消息时回调
         * 
         * @param message 消息对象
         */
        void onUnicastMessage(Message message);

        /**
         * 收到广播消息时回调
         * 
         * @param message 消息对象
         */
        void onBroadcastMessage(Message message);

        /**
         * 收到系统消息时回调
         * 
         * @param message 消息对象
         */
        void onSystemMessage(Message message);

        /**
         * 收到确认消息时回调
         * 
         * @param message 消息对象
         */
        void onAckMessage(Message message);

        /**
         * 收到心跳消息时回调
         * 
         * @param message 消息对象
         */
        void onHeartbeatMessage(Message message);
    }
}
