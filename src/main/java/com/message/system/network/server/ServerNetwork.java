package com.message.system.network.server;

import com.message.system.common.exception.CommException;
import com.message.system.config.SystemConfig;
import com.message.system.util.LogUtil;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * 服务端网络管理类
 * 负责ServerSocket的创建、监听、接收客户端连接
 * 体现操作系统的端口监听机制和TCP三次握手过程
 */
public class ServerNetwork {

    private ServerSocket serverSocket; // 服务端Socket
    private boolean isRunning; // 服务运行状态标志
    private int port; // 监听端口
    private Thread acceptThread; // 接收连接的线程
    private ClientConnectionHandler connectionHandler; // 客户端连接处理器（回调接口）

    /**
     * 构造方法
     */
    public ServerNetwork() {
        this.isRunning = false;
    }

    /**
     * 设置客户端连接处理器
     * 当有新客户端连接时，会回调此处理器
     * 
     * @param handler 连接处理器
     */
    public void setConnectionHandler(ClientConnectionHandler handler) {
        this.connectionHandler = handler;
    }

    /**
     * 初始化ServerSocket
     * 创建ServerSocket并绑定端口，设置Socket选项
     * 
     * @throws CommException 初始化失败时抛出
     */
    private void initServerSocket() throws CommException {
        port = SystemConfig.getInstance().getPort();
        try {
            serverSocket = new ServerSocket(port);
            // 允许端口复用，避免TIME_WAIT状态导致端口无法立即重用
            serverSocket.setReuseAddress(true);
            // 设置为阻塞模式（0表示无限等待）
            serverSocket.setSoTimeout(0);
            LogUtil.info("服务端Socket初始化成功，监听端口: " + port);
        } catch (IOException e) {
            String errorMsg = "服务端Socket初始化失败，端口: " + port;
            if (e.getMessage().contains("Address already in use")) {
                errorMsg += " (端口已被占用)";
            }
            LogUtil.error(errorMsg, e);
            throw new CommException("SERVER_INIT_ERROR", errorMsg);
        }
    }

    /**
     * 启动服务端
     * 初始化ServerSocket并启动监听线程
     * 
     * @throws CommException 启动失败时抛出
     */
    public void start() throws CommException {
        if (isRunning) {
            LogUtil.warn("服务端已经在运行中");
            return;
        }

        // 初始化ServerSocket
        initServerSocket();

        // 设置运行标志
        isRunning = true;

        // 启动监听线程
        acceptThread = new Thread(() -> {
            LogUtil.info("服务端监听线程已启动");
            while (isRunning) {
                try {
                    // 接收客户端连接（阻塞调用）
                    Socket clientSocket = acceptClient();

                    // 处理新客户端连接
                    if (clientSocket != null && connectionHandler != null) {
                        connectionHandler.handleNewConnection(clientSocket);
                    }
                } catch (CommException e) {
                    // acceptClient抛出的异常
                    if (isRunning) {
                        LogUtil.error("接收客户端连接失败: " + e.getErrorMsg());
                    }
                } catch (Exception e) {
                    if (isRunning) {
                        LogUtil.error("接收客户端连接失败", e);
                    }
                }
            }
            LogUtil.info("服务端监听线程已停止");
        }, "ServerAcceptThread");

        acceptThread.start();
        LogUtil.info("服务端启动成功");
    }

    /**
     * 接收客户端连接
     * 阻塞等待客户端连接，对应操作系统的accept()系统调用
     * 
     * @return 客户端Socket连接
     * @throws CommException 接收连接失败时抛出
     */
    public Socket acceptClient() throws CommException {
        // 检查ServerSocket是否已初始化
        if (serverSocket == null || serverSocket.isClosed()) {
            throw new CommException("SERVER_NOT_INIT", "ServerSocket未初始化或已关闭");
        }

        // 注意：连接数限制由上层业务层（SocketManager）控制
        // 这里只负责接收连接

        try {
            // 阻塞等待客户端连接（TCP三次握手）
            Socket clientSocket = serverSocket.accept();

            // 获取客户端信息
            String clientAddress = clientSocket.getInetAddress().getHostAddress();
            int clientPort = clientSocket.getPort();

            LogUtil.info("接收到客户端连接: " + clientAddress + ":" + clientPort);

            return clientSocket;
        } catch (IOException e) {
            throw new CommException("ACCEPT_CLIENT_ERROR", "接收客户端连接失败: " + e.getMessage());
        }
    }

    /**
     * 停止服务端
     * 优雅关闭ServerSocket和监听线程
     */
    public void stop() {
        if (!isRunning) {
            LogUtil.warn("服务端未运行");
            return;
        }

        LogUtil.info("正在停止服务端...");

        // 设置运行标志为false
        isRunning = false;

        // 关闭ServerSocket（会导致accept()抛出异常，从而退出监听循环）
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
                LogUtil.info("ServerSocket已关闭");
            }
        } catch (IOException e) {
            LogUtil.error("关闭ServerSocket失败", e);
        }

        // 等待监听线程结束
        if (acceptThread != null && acceptThread.isAlive()) {
            try {
                acceptThread.join(3000); // 最多等待3秒
                if (acceptThread.isAlive()) {
                    LogUtil.warn("监听线程未能在指定时间内结束");
                }
            } catch (InterruptedException e) {
                LogUtil.error("等待监听线程结束时被中断", e);
                Thread.currentThread().interrupt();
            }
        }

        // 清理资源
        serverSocket = null;

        LogUtil.info("服务端已停止");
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
     * 获取监听端口
     * 
     * @return 监听端口号
     */
    public int getPort() {
        return port;
    }

    /**
     * 获取ServerSocket对象
     * 
     * @return ServerSocket对象
     */
    public ServerSocket getServerSocket() {
        return serverSocket;
    }

    /**
     * 客户端连接处理器接口
     * 用于回调处理新的客户端连接
     */
    public interface ClientConnectionHandler {
        /**
         * 处理新的客户端连接
         * 
         * @param clientSocket 客户端Socket
         */
        void handleNewConnection(Socket clientSocket);
    }
}
