package com.message.system.network.server;

import com.message.system.util.LogUtil;

import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Socket连接管理类
 * 管理所有客户端的Socket连接
 * 提供连接的增删查功能，检测连接有效性
 * 使用ConcurrentHashMap保证线程安全
 */
public class SocketManager {

    // 存储所有客户端Socket连接：clientId -> Socket
    private final ConcurrentHashMap<String, Socket> socketMap;

    /**
     * 构造方法
     */
    public SocketManager() {
        this.socketMap = new ConcurrentHashMap<>();
    }

    /**
     * 添加Socket连接
     * 
     * @param clientId 客户端ID
     * @param socket   Socket连接
     * @return true表示添加成功，false表示该客户端已存在
     */
    public boolean addSocket(String clientId, Socket socket) {
        if (clientId == null || socket == null) {
            LogUtil.warn("添加Socket失败：clientId或socket为null");
            return false;
        }

        // 检查是否已存在
        if (socketMap.containsKey(clientId)) {
            LogUtil.warn("客户端已存在，将替换旧连接: " + clientId);
            // 关闭旧连接
            Socket oldSocket = socketMap.get(clientId);
            closeSocket(oldSocket);
        }

        socketMap.put(clientId, socket);
        LogUtil.info("添加Socket连接: " + clientId + " (总连接数: " + socketMap.size() + ")");
        return true;
    }

    /**
     * 移除Socket连接
     * 
     * @param clientId 客户端ID
     * @return true表示移除成功，false表示客户端不存在
     */
    public boolean removeSocket(String clientId) {
        if (clientId == null) {
            return false;
        }

        Socket socket = socketMap.remove(clientId);
        if (socket != null) {
            closeSocket(socket);
            LogUtil.info("移除Socket连接: " + clientId + " (剩余连接数: " + socketMap.size() + ")");
            return true;
        }
        return false;
    }

    /**
     * 获取Socket连接
     * 
     * @param clientId 客户端ID
     * @return Socket连接，不存在返回null
     */
    public Socket getSocket(String clientId) {
        return socketMap.get(clientId);
    }

    /**
     * 检查客户端是否在线（连接是否存在且有效）
     * 
     * @param clientId 客户端ID
     * @return true表示在线，false表示不在线
     */
    public boolean isConnected(String clientId) {
        Socket socket = socketMap.get(clientId);
        if (socket == null) {
            return false;
        }
        // 检查Socket是否有效
        return socket.isConnected() && !socket.isClosed();
    }

    /**
     * 获取当前连接数
     * 
     * @return 连接数
     */
    public int getConnectionCount() {
        return socketMap.size();
    }

    /**
     * 获取所有在线客户端ID
     * 
     * @return 客户端ID数组
     */
    public String[] getOnlineClientIds() {
        return socketMap.keySet().toArray(new String[0]);
    }

    /**
     * 检查是否包含指定客户端
     * 
     * @param clientId 客户端ID
     * @return true表示包含，false表示不包含
     */
    public boolean containsClient(String clientId) {
        return socketMap.containsKey(clientId);
    }

    /**
     * 关闭所有Socket连接
     */
    public void closeAll() {
        LogUtil.info("正在关闭所有Socket连接，当前连接数: " + socketMap.size());

        for (String clientId : socketMap.keySet()) {
            Socket socket = socketMap.get(clientId);
            closeSocket(socket);
            LogUtil.debug("关闭客户端连接: " + clientId);
        }

        socketMap.clear();
        LogUtil.info("所有Socket连接已关闭");
    }

    /**
     * 清理无效的Socket连接
     * 遍历所有连接，移除已关闭或无效的连接
     * 
     * @return 清理的连接数
     */
    public int cleanInvalidSockets() {
        int cleanCount = 0;

        for (String clientId : socketMap.keySet()) {
            Socket socket = socketMap.get(clientId);
            if (socket == null || socket.isClosed() || !socket.isConnected()) {
                socketMap.remove(clientId);
                closeSocket(socket);
                cleanCount++;
                LogUtil.debug("清理无效连接: " + clientId);
            }
        }

        if (cleanCount > 0) {
            LogUtil.info("清理了 " + cleanCount + " 个无效连接");
        }

        return cleanCount;
    }

    /**
     * 关闭单个Socket连接
     * 
     * @param socket 要关闭的Socket
     */
    private void closeSocket(Socket socket) {
        if (socket != null && !socket.isClosed()) {
            try {
                // 关闭输入输出流
                if (socket.getInputStream() != null) {
                    socket.getInputStream().close();
                }
                if (socket.getOutputStream() != null) {
                    socket.getOutputStream().close();
                }
                // 关闭Socket
                socket.close();
            } catch (IOException e) {
                LogUtil.error("关闭Socket失败", e);
            }
        }
    }

    /**
     * 获取所有Socket连接的详细信息
     * 
     * @return 连接信息字符串
     */
    public String getConnectionInfo() {
        StringBuilder info = new StringBuilder();
        info.append("当前连接数: ").append(socketMap.size()).append("\n");
        info.append("客户端列表:\n");

        for (String clientId : socketMap.keySet()) {
            Socket socket = socketMap.get(clientId);
            if (socket != null) {
                info.append("  - ").append(clientId)
                        .append(" [").append(socket.getInetAddress().getHostAddress())
                        .append(":").append(socket.getPort())
                        .append("] 状态: ").append(isConnected(clientId) ? "在线" : "离线")
                        .append("\n");
            }
        }

        return info.toString();
    }
}
