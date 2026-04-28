package com.message.system.business.server;

import com.message.system.common.entity.Message;
import com.message.system.util.LogUtil;

/**
 * 消息路由转发类
 * 根据消息类型和接收方路由消息
 * 实现单播和广播消息的转发
 */
public class MessageRouter {

    private ClientManager clientManager;
    private OfflineMessageManager offlineMsgManager;

    public MessageRouter(ClientManager clientManager, OfflineMessageManager offlineMsgManager) {
        this.clientManager = clientManager;
        this.offlineMsgManager = offlineMsgManager;
    }

    /**
     * 路由单播消息
     */
    public void routeUnicast(Message message) {
        String receiverId = message.getReceiveId();
        ClientHandler handler = clientManager.getClient(receiverId);

        if (handler != null) {
            handler.sendMessage(message);
            LogUtil.debug("单播消息已转发: " + receiverId);
        } else {
            // 接收方不在线，存入离线消息
            offlineMsgManager.saveOfflineMessage(receiverId, message);
            LogUtil.info("接收方不在线，消息已保存: " + receiverId);
        }
    }

    /**
     * 路由广播消息
     */
    public void routeBroadcast(Message message) {
        ClientHandler[] clients = clientManager.getAllClients();
        int successCount = 0;

        for (ClientHandler handler : clients) {
            if (handler.sendMessage(message)) {
                successCount++;
            }
        }

        LogUtil.info("广播消息已发送: " + successCount + "/" + clients.length);
    }
}
