package com.message.system.network.client;

import com.message.system.common.constant.ConnectState;
import com.message.system.common.exception.CommException;
import com.message.system.config.ClientConfig;
import com.message.system.util.LogUtil;
import com.message.system.util.ThreadUtil;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 客户端网络管理类
 * 负责客户端Socket的创建、连接、断开和重连
 * 体现操作系统的TCP连接建立过程（三次握手）
 */
public class ClientNetwork {

    private Socket socket; // 客户端Socket
    private String serverIp; // 服务端IP
    private int serverPort; // 服务端端口
    private ConnectState state; // 连接状态
    private int connectTimeout; // 连接超时时间(ms)

    /**
     * 构造方法
     * 从配置中读取服务端地址和端口
     */
    public ClientNetwork() {
        ClientConfig config = ClientConfig.getInstance();
        this.serverIp = config.getServerIp();
        this.serverPort = config.getServerPort();
        this.connectTimeout = config.getReconnectInterval();
        this.state = ConnectState.DISCONNECTED;
    }

    /**
     * 构造方法（指定服务端地址）
     * 
     * @param serverIp   服务端IP
     * @param serverPort 服务端端口
     */
    public ClientNetwork(String serverIp, int serverPort) {
        this.serverIp = serverIp;
        this.serverPort = serverPort;
        this.connectTimeout = ClientConfig.getInstance().getReconnectInterval();
        this.state = ConnectState.DISCONNECTED;
    }

    /**
     * 连接到服务端
     * 创建Socket并连接到指定的服务端地址
     * 
     * @return true表示连接成功，false表示连接失败
     */
    public boolean connect() {
        if (state == ConnectState.CONNECTED) {
            LogUtil.warn("客户端已经连接到服务端");
            return true;
        }

        try {
            LogUtil.info("正在连接服务端: " + serverIp + ":" + serverPort);
            state = ConnectState.CONNECTING;

            // 创建Socket
            socket = new Socket();

            // 设置连接超时
            InetSocketAddress address = new InetSocketAddress(serverIp, serverPort);
            socket.connect(address, connectTimeout);

            // 设置Socket选项
            socket.setKeepAlive(true); // 启用TCP保活机制
            socket.setTcpNoDelay(true); // 禁用Nagle算法，减少延迟
            socket.setSoTimeout(0); // 设置为阻塞模式，当数据到达时，转为就绪状态

            state = ConnectState.CONNECTED;
            LogUtil.info("连接服务端成功: " + serverIp + ":" + serverPort);
            return true;

        } catch (IOException e) {
            state = ConnectState.DISCONNECTED;
            LogUtil.error("连接服务端失败: " + serverIp + ":" + serverPort, e);
            return false;
        }
    }

    /**
     * 断开连接
     * 关闭Socket连接
     */
    public void disconnect() {
        if (state == ConnectState.DISCONNECTED) {
            return;
        }

        LogUtil.info("正在断开连接...");
        state = ConnectState.DISCONNECTING;

        try {
            if (socket != null && !socket.isClosed()) {
                // 关闭Socket（会自动关闭输入输出流）
                socket.close();
            }
            LogUtil.info("连接已断开");
        } catch (IOException e) {
            // 正常关闭时可能出现的异常，使用debug级别
            LogUtil.debug("断开连接时的IO异常: " + e.getMessage());
        } finally {
            socket = null;
            state = ConnectState.DISCONNECTED;
        }
    }

    /**
     * 重新连接
     * 先断开当前连接，然后重新连接
     * 
     * @return true表示重连成功，false表示重连失败
     */
    public boolean reconnect() {
        LogUtil.info("正在尝试重新连接...");
        state = ConnectState.RECONNECTING;

        // 先断开当前连接
        disconnect();

        // 短暂延迟后重连
        ThreadUtil.sleep(1000);

        // 重新连接
        return connect();
    }

    /**
     * 自动重连（带重试次数）
     * 使用指数退避策略，避免频繁重连
     * 
     * @param maxRetries 最大重试次数
     * @return true表示重连成功，false表示重连失败
     */
    public boolean reconnectWithRetry(int maxRetries) {
        ClientConfig config = ClientConfig.getInstance();
        int retryInterval = config.getReconnectInterval();

        for (int i = 1; i <= maxRetries; i++) {
            LogUtil.info("第 " + i + " 次重连尝试...");

            if (reconnect()) {
                LogUtil.info("重连成功");
                return true;
            }

            if (i < maxRetries) {
                // 指数退避：每次重试间隔翻倍
                int delay = retryInterval * i;
                LogUtil.info("重连失败，" + delay + "ms 后重试");
                ThreadUtil.sleep(delay);
            }
        }

        LogUtil.error("重连失败，已达到最大重试次数: " + maxRetries);
        return false;
    }

    /**
     * 检查连接状态
     * 
     * @return true表示已连接，false表示未连接
     */
    public boolean isConnected() {
        if (socket == null) {
            return false;
        }
        return socket.isConnected() && !socket.isClosed() && state == ConnectState.CONNECTED;
    }

    /**
     * 获取Socket对象
     * 
     * @return Socket对象
     * @throws CommException 如果未连接则抛出异常
     */
    public Socket getSocket() throws CommException {
        if (socket == null || !isConnected()) {
            throw new CommException("NOT_CONNECTED", "客户端未连接到服务端");
        }
        return socket;
    }

    /**
     * 获取连接状态
     * 
     * @return 连接状态
     */
    public ConnectState getState() {
        return state;
    }

    /**
     * 获取服务端IP
     * 
     * @return 服务端IP
     */
    public String getServerIp() {
        return serverIp;
    }

    /**
     * 设置服务端IP
     * 
     * @param serverIp 服务端IP
     */
    public void setServerIp(String serverIp) {
        this.serverIp = serverIp;
    }

    /**
     * 获取服务端端口
     * 
     * @return 服务端端口
     */
    public int getServerPort() {
        return serverPort;
    }

    /**
     * 设置服务端端口
     * 
     * @param serverPort 服务端端口
     */
    public void setServerPort(int serverPort) {
        this.serverPort = serverPort;
    }

    /**
     * 获取连接超时时间
     * 
     * @return 连接超时时间(ms)
     */
    public int getConnectTimeout() {
        return connectTimeout;
    }

    /**
     * 设置连接超时时间
     * 
     * @param connectTimeout 连接超时时间(ms)
     */
    public void setConnectTimeout(int connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    /**
     * 获取连接信息
     * 
     * @return 连接信息字符串
     */
    public String getConnectionInfo() {
        StringBuilder info = new StringBuilder();
        info.append("服务端地址: ").append(serverIp).append(":").append(serverPort).append("\n");
        info.append("连接状态: ").append(state).append("\n");

        if (socket != null && isConnected()) {
            info.append("本地地址: ").append(socket.getLocalAddress().getHostAddress())
                    .append(":").append(socket.getLocalPort()).append("\n");
            info.append("远程地址: ").append(socket.getInetAddress().getHostAddress())
                    .append(":").append(socket.getPort()).append("\n");
        }

        return info.toString();
    }
}
