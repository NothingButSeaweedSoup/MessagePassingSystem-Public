package com.message.system.business.server;

import com.message.system.common.constant.MessageType;
import com.message.system.common.entity.Message;
import com.message.system.common.exception.CommException;
import com.message.system.config.ServerConfig;
import com.message.system.config.SystemConfig;
import com.message.system.network.server.ServerNetwork;
import com.message.system.network.server.SocketManager;
import com.message.system.util.LogUtil;
import com.message.system.util.ThreadUtil;

import java.net.Socket;
import java.util.concurrent.ExecutorService;

/**
 * 服务端业务核心类
 * 协调各个业务模块，处理客户端的登录/登出请求
 * 分发消息到对应的处理器，管理服务端的业务生命周期
 * 体现操作系统的进程调度和资源管理
 */
public class ServerBiz {

    private ServerNetwork serverNetwork; // 服务端网络管理器
    private SocketManager socketManager; // Socket连接管理器
    private ClientManager clientManager; // 客户端管理器
    private MessageRouter messageRouter; // 消息路由器
    private OfflineMessageManager offlineMsgManager; // 离线消息管理器

    private ExecutorService threadPool; // 线程池
    private boolean isRunning; // 运行状态

    /**
     * 构造方法
     */
    public ServerBiz() {
        this.serverNetwork = new ServerNetwork();
        this.socketManager = new SocketManager();
        this.clientManager = new ClientManager();
        this.offlineMsgManager = new OfflineMessageManager();
        this.messageRouter = new MessageRouter(clientManager, offlineMsgManager);
        this.isRunning = false;

        // 创建线程池
        SystemConfig config = SystemConfig.getInstance();
        this.threadPool = ThreadUtil.createFixedThreadPool(
                config.getCorePoolSize(), "ServerBiz-Worker");
    }

    /**
     * 启动服务端业务层
     * 
     * @throws CommException 启动失败时抛出
     */
    public void start() throws CommException {
        if (isRunning) {
            LogUtil.warn("服务端业务层已经在运行中");
            return;
        }

        LogUtil.separator("启动服务端");

        // 设置连接处理器
        serverNetwork.setConnectionHandler(this::handleNewConnection);

        // 启动网络层
        serverNetwork.start();

        // 加载离线消息
        offlineMsgManager.loadFromDisk();

        isRunning = true;
        LogUtil.info("服务端业务层启动成功");
        LogUtil.separator();
    }

    /**
     * 停止服务端业务层
     */
    public void stop() {
        if (!isRunning) {
            LogUtil.warn("服务端业务层未运行");
            return;
        }

        LogUtil.separator("停止服务端");

        isRunning = false;

        // 断开所有客户端
        clientManager.disconnectAll();

        // 关闭所有Socket连接
        socketManager.closeAll();

        // 停止网络层
        serverNetwork.stop();

        // 保存离线消息
        offlineMsgManager.persistToDisk();

        // 关闭线程池
        ThreadUtil.shutdown(threadPool);

        LogUtil.info("服务端业务层已停止");
        LogUtil.separator();
    }

    /**
     * 处理新的客户端连接
     * 当有新客户端连接时，由ServerNetwork回调此方法
     * 
     * @param clientSocket 客户端Socket
     */
    private void handleNewConnection(Socket clientSocket) {
        // 检查是否达到最大连接数
        ServerConfig serverConfig = ServerConfig.getInstance();
        int maxConnections = serverConfig.getMaxConnections();

        if (socketManager.getConnectionCount() >= maxConnections) {
            LogUtil.warn("已达到最大连接数限制: " + maxConnections);
            try {
                clientSocket.close();
            } catch (Exception e) {
                LogUtil.error("关闭超出限制的连接失败", e);
            }
            return;
        }

        // 提交到线程池处理
        threadPool.submit(() -> {
            try {
                // 创建客户端处理器
                ClientHandler handler = new ClientHandler(clientSocket, this);

                // 等待客户端发送登录消息
                // 登录成功后，ClientHandler会调用handleLogin方法
                handler.start();

            } catch (Exception e) {
                LogUtil.error("处理新连接时发生异常", e);
                try {
                    clientSocket.close();
                } catch (Exception ex) {
                    LogUtil.error("关闭连接失败", ex);
                }
            }
        });
    }

    /**
     * 处理客户端登录
     * 
     * @param clientId 客户端ID
     * @param handler  客户端处理器
     * @return true表示登录成功，false表示登录失败
     */
    public boolean handleLogin(String clientId, ClientHandler handler) {
        if (clientId == null || clientId.trim().isEmpty()) {
            LogUtil.warn("登录失败：客户端ID为空");
            return false;
        }

        // 检查客户端是否已登录
        if (clientManager.isOnline(clientId)) {
            LogUtil.warn("客户端已登录，将断开旧连接: " + clientId);
            // 断开旧连接
            clientManager.removeClient(clientId);
        }

        // 添加到客户端管理器
        clientManager.addClient(clientId, handler);

        // 添加Socket到管理器
        socketManager.addSocket(clientId, handler.getSocket());

        LogUtil.info("客户端登录成功: " + clientId +
                " (在线人数: " + clientManager.getOnlineCount() + ")");

        // 推送离线消息
        pushOfflineMessages(clientId);

        // 发送登录成功消息
        Message loginSuccessMsg = new Message("server", clientId,
                "登录成功，欢迎使用消息系统！", MessageType.SYSTEM);
        handler.sendMessage(loginSuccessMsg);

        return true;
    }

    /**
     * 处理客户端登出
     * 
     * @param clientId 客户端ID
     */
    public void handleLogout(String clientId) {
        if (clientId == null) {
            return;
        }

        // 从客户端管理器移除
        clientManager.removeClient(clientId);

        // 从Socket管理器移除
        socketManager.removeSocket(clientId);

        LogUtil.info("客户端登出: " + clientId +
                " (在线人数: " + clientManager.getOnlineCount() + ")");
    }

    /**
     * 处理接收到的消息
     * 根据消息类型分发到不同的处理方法
     * 
     * @param message 消息对象
     */
    public void handleMessage(Message message) {
        if (message == null) {
            LogUtil.warn("收到null消息");
            return;
        }

        LogUtil.debug("处理消息: " + message.getMessageId() + " [" + message.getType() + "]");

        // 根据消息类型分发
        switch (message.getType()) {
            case LOGIN:
                // 登录消息由ClientHandler处理
                break;

            case LOGOUT:
                handleLogout(message.getSendId());
                break;

            case UNICAST:
                // 单播消息
                messageRouter.routeUnicast(message);
                break;

            case BROADCAST:
                // 广播消息
                messageRouter.routeBroadcast(message);
                break;

            case HEARTBEAT:
                // 心跳消息
                handleHeartbeat(message);
                break;

            case ACK:
                // 确认消息
                LogUtil.debug("收到ACK消息: " + message.getMessageId());
                break;

            case SYSTEM:
                // 系统消息
                LogUtil.info("收到系统消息: " + message.getContent());
                break;

            default:
                LogUtil.warn("未知的消息类型: " + message.getType());
                break;
        }
    }

    /**
     * 处理心跳消息
     * 
     * @param message 心跳消息
     */
    private void handleHeartbeat(Message message) {
        String clientId = message.getSendId();
        ClientHandler handler = clientManager.getClient(clientId);

        if (handler != null) {
            // 更新心跳时间
            handler.updateHeartbeatTime();
            LogUtil.debug("收到心跳: " + clientId);
        }
    }

    /**
     * 推送离线消息
     * 
     * @param clientId 客户端ID
     */
    private void pushOfflineMessages(String clientId) {
        if (!ServerConfig.getInstance().isEnableOfflineMsg()) {
            return;
        }

        // 获取离线消息
        Message[] offlineMessages = offlineMsgManager.getOfflineMessages(clientId);

        if (offlineMessages == null || offlineMessages.length == 0) {
            return;
        }

        LogUtil.info("推送离线消息: " + clientId + " (数量: " + offlineMessages.length + ")");

        // 获取客户端处理器
        ClientHandler handler = clientManager.getClient(clientId);
        if (handler == null) {
            LogUtil.warn("客户端不在线，无法推送离线消息: " + clientId);
            return;
        }

        // 发送离线消息
        for (Message message : offlineMessages) {
            handler.sendMessage(message);
            ThreadUtil.sleep(100); // 避免发送过快
        }

        // 清除已推送的离线消息
        offlineMsgManager.clearOfflineMessages(clientId);

        LogUtil.info("离线消息推送完成: " + clientId);
    }

    /**
     * 广播系统消息
     * 
     * @param content 消息内容
     */
    public void broadcastSystemMessage(String content) {
        Message systemMsg = new Message("server", null, content, MessageType.SYSTEM);
        messageRouter.routeBroadcast(systemMsg);
        LogUtil.info("系统消息已广播: " + content);
    }

    /**
     * 获取在线客户端列表
     * 
     * @return 在线客户端ID数组
     */
    public String[] getOnlineClients() {
        return clientManager.getOnlineClientIds();
    }

    /**
     * 获取在线人数
     * 
     * @return 在线人数
     */
    public int getOnlineCount() {
        return clientManager.getOnlineCount();
    }

    /**
     * 获取在线客户端数量（别名方法）
     * 
     * @return 在线客户端数量
     */
    public int getOnlineClientCount() {
        return getOnlineCount();
    }

    /**
     * 获取在线客户端列表字符串
     * 
     * @return 客户端列表字符串
     */
    public String getClientList() {
        String[] clientIds = getOnlineClients();
        if (clientIds == null || clientIds.length == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < clientIds.length; i++) {
            sb.append((i + 1)).append(". ").append(clientIds[i]);

            // 获取客户端详细信息
            ClientHandler handler = clientManager.getClient(clientIds[i]);
            if (handler != null) {
                sb.append(" (连接时长: ").append(handler.getConnectDuration() / 1000).append("秒)");
            }

            if (i < clientIds.length - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * 获取服务端统计信息
     * 
     * @return 统计信息字符串
     */
    public String getStatistics() {
        StringBuilder stats = new StringBuilder();
        stats.append("========== 服务端统计信息 ==========\n");
        stats.append("运行状态: ").append(isRunning ? "运行中" : "已停止").append("\n");
        stats.append("监听端口: ").append(serverNetwork.getPort()).append("\n");
        stats.append("在线人数: ").append(clientManager.getOnlineCount()).append("\n");
        stats.append("连接总数: ").append(socketManager.getConnectionCount()).append("\n");

        if (ServerConfig.getInstance().isEnableOfflineMsg()) {
            stats.append("离线消息: ").append(offlineMsgManager.getTotalOfflineMessageCount()).append(" 条\n");
        }

        stats.append("====================================");
        return stats.toString();
    }

    /**
     * 踢出客户端
     * 
     * @param clientId 客户端ID
     * @return true表示成功，false表示失败
     */
    public boolean kickClient(String clientId) {
        ClientHandler handler = clientManager.getClient(clientId);
        if (handler == null) {
            LogUtil.warn("客户端不在线，无法踢出: " + clientId);
            return false;
        }

        // 发送踢出通知
        Message kickMsg = new Message("server", clientId,
                "您已被管理员踢出", MessageType.SYSTEM);
        handler.sendMessage(kickMsg);

        // 断开连接
        handler.disconnect();

        LogUtil.info("客户端已被踢出: " + clientId);
        return true;
    }

    /**
     * 检查服务端是否正在运行
     * 
     * @return true表示正在运行，false表示未运行
     */
    public boolean isRunning() {
        return isRunning;
    }

    /**
     * 获取客户端管理器
     * 
     * @return 客户端管理器
     */
    public ClientManager getClientManager() {
        return clientManager;
    }

    /**
     * 获取Socket管理器
     * 
     * @return Socket管理器
     */
    public SocketManager getSocketManager() {
        return socketManager;
    }

    /**
     * 获取消息路由器
     * 
     * @return 消息路由器
     */
    public MessageRouter getMessageRouter() {
        return messageRouter;
    }

    /**
     * 获取离线消息管理器
     * 
     * @return 离线消息管理器
     */
    public OfflineMessageManager getOfflineMessageManager() {
        return offlineMsgManager;
    }
}
