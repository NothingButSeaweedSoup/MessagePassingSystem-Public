package com.message.system.business.server;

import com.message.system.util.LogUtil;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线客户端管理类
 * 管理所有在线客户端，提供客户端的增删查功能
 * 使用ConcurrentHashMap保证线程安全
 * 体现操作系统的进程表管理和临界区保护
 */
public class ClientManager {

    // 存储所有在线客户端：clientId -> ClientHandler
    private final ConcurrentHashMap<String, ClientHandler> clientMap;

    /**
     * 构造方法
     */
    public ClientManager() {
        this.clientMap = new ConcurrentHashMap<>();
    }

    /**
     * 添加客户端
     * 
     * @param clientId 客户端ID
     * @param handler  客户端处理器
     * @return true表示添加成功，false表示客户端已存在
     */
    public boolean addClient(String clientId, ClientHandler handler) {
        if (clientId == null || handler == null) {
            LogUtil.warn("添加客户端失败：clientId或handler为null");
            return false;
        }

        // 检查是否已存在
        if (clientMap.containsKey(clientId)) {
            LogUtil.warn("客户端已存在，将替换旧连接: " + clientId);
            // 断开旧连接
            ClientHandler oldHandler = clientMap.get(clientId);
            if (oldHandler != null) {
                oldHandler.disconnect();
            }
        }

        clientMap.put(clientId, handler);
        LogUtil.info("添加客户端: " + clientId + " (在线人数: " + clientMap.size() + ")");
        return true;
    }

    /**
     * 移除客户端
     * 
     * @param clientId 客户端ID
     * @return true表示移除成功，false表示客户端不存在
     */
    public boolean removeClient(String clientId) {
        if (clientId == null) {
            return false;
        }

        ClientHandler handler = clientMap.remove(clientId);
        if (handler != null) {
            handler.disconnect();
            LogUtil.info("移除客户端: " + clientId + " (在线人数: " + clientMap.size() + ")");
            return true;
        }
        return false;
    }

    /**
     * 获取客户端处理器
     * 
     * @param clientId 客户端ID
     * @return 客户端处理器，不存在返回null
     */
    public ClientHandler getClient(String clientId) {
        return clientMap.get(clientId);
    }

    /**
     * 检查客户端是否在线
     * 
     * @param clientId 客户端ID
     * @return true表示在线，false表示不在线
     */
    public boolean isOnline(String clientId) {
        return clientMap.containsKey(clientId);
    }

    /**
     * 获取在线人数
     * 
     * @return 在线人数
     */
    public int getOnlineCount() {
        return clientMap.size();
    }

    /**
     * 获取所有在线客户端ID
     * 
     * @return 客户端ID数组
     */
    public String[] getOnlineClientIds() {
        return clientMap.keySet().toArray(new String[0]);
    }

    /**
     * 获取所有客户端处理器
     * 
     * @return 客户端处理器数组
     */
    public ClientHandler[] getAllClients() {
        return clientMap.values().toArray(new ClientHandler[0]);
    }

    /**
     * 断开所有客户端
     */
    public void disconnectAll() {
        LogUtil.info("正在断开所有客户端，当前在线: " + clientMap.size());

        for (String clientId : clientMap.keySet()) {
            ClientHandler handler = clientMap.get(clientId);
            if (handler != null) {
                handler.disconnect();
                LogUtil.debug("断开客户端: " + clientId);
            }
        }

        clientMap.clear();
        LogUtil.info("所有客户端已断开");
    }

    /**
     * 获取在线客户端信息
     * 
     * @return 客户端信息字符串
     */
    public String getOnlineInfo() {
        StringBuilder info = new StringBuilder();
        info.append("在线人数: ").append(clientMap.size()).append("\n");
        info.append("客户端列表:\n");

        for (String clientId : clientMap.keySet()) {
            info.append("  - ").append(clientId).append("\n");
        }

        return info.toString();
    }
}
