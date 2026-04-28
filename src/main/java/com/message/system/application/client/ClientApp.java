package com.message.system.application.client;

import com.message.system.business.client.ClientBiz;
import com.message.system.business.client.MessageDistributor;
import com.message.system.common.entity.Message;
import com.message.system.config.ClientConfig;
import com.message.system.util.LogUtil;

import java.util.Scanner;

/**
 * 客户端应用程序入口
 * 提供命令行交互界面，管理客户端的连接、登录和消息发送
 */
public class ClientApp {

    private ClientBiz clientBiz;
    private volatile boolean running;
    private String clientId;

    /**
     * 构造方法
     */
    public ClientApp() {
        ClientConfig config = ClientConfig.getInstance();
        this.clientBiz = new ClientBiz(config.getServerIp(), config.getServerPort());
        this.running = false;

        // 设置消息监听器
        setupMessageListener();
    }

    /**
     * 设置消息监听器
     */
    private void setupMessageListener() {
        clientBiz.setMessageListener(new MessageDistributor.MessageListener() {
            @Override
            public void onUnicastMessage(Message message) {
                System.out.println("\n[" + message.getSendId() + " -> 你]: " + message.getContent());
                System.out.print("Client> ");
            }

            @Override
            public void onBroadcastMessage(Message message) {
                System.out.println("\n[广播 - " + message.getSendId() + "]: " + message.getContent());
                System.out.print("Client> ");
            }

            @Override
            public void onSystemMessage(Message message) {
                System.out.println("\n[系统消息]: " + message.getContent());
                System.out.print("Client> ");
            }

            @Override
            public void onAckMessage(Message message) {
                // ACK消息不显示
            }

            @Override
            public void onHeartbeatMessage(Message message) {
                // 心跳消息不显示
            }
        });
    }

    /**
     * 启动客户端应用
     */
    public void start() {
        LogUtil.info("=== 消息传递系统 - 客户端 ===");

        Scanner scanner = new Scanner(System.in);

        // 连接到服务端
        if (!connectToServer()) {
            LogUtil.error("连接服务端失败，程序退出");
            return;
        }

        // 登录
        if (!loginToServer(scanner)) {
            LogUtil.error("登录失败，程序退出");
            return;
        }

        running = true;

        // 显示帮助信息
        showHelp();

        // 启动命令行交互
        startCommandLine(scanner);

        scanner.close();
    }

    /**
     * 连接到服务端
     * 
     * @return true表示连接成功，false表示连接失败
     */
    private boolean connectToServer() {
        LogUtil.info("正在连接到服务端...");
        return clientBiz.connect();
    }

    /**
     * 登录到服务端
     * 
     * @param scanner 输入扫描器
     * @return true表示登录成功，false表示登录失败
     */
    private boolean loginToServer(Scanner scanner) {
        System.out.print("请输入客户端ID: ");
        clientId = scanner.nextLine().trim();

        if (clientId.isEmpty()) {
            LogUtil.error("客户端ID不能为空");
            return false;
        }

        return clientBiz.login(clientId);
    }

    /**
     * 启动命令行交互
     * 
     * @param scanner 输入扫描器
     */
    private void startCommandLine(Scanner scanner) {
        while (running) {
            System.out.print("\nClient> ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            handleCommand(input);
        }
    }

    /**
     * 处理命令
     * 
     * @param input 用户输入
     */
    private void handleCommand(String input) {
        String[] parts = input.split("\\s+", 2);
        String command = parts[0].toLowerCase();

        switch (command) {
            case "help":
            case "h":
                showHelp();
                break;

            case "send":
            case "s":
                if (parts.length < 2) {
                    LogUtil.warn("用法: send <目标ID> <消息内容>");
                } else {
                    handleSendCommand(parts[1]);
                }
                break;

            case "broadcast":
            case "b":
                if (parts.length < 2) {
                    LogUtil.warn("用法: broadcast <消息内容>");
                } else {
                    clientBiz.broadcastMessage(parts[1]);
                }
                break;

            case "status":
                showStatus();
                break;

            case "stats":
                showStatistics();
                break;

            case "reconnect":
            case "r":
                reconnect();
                break;

            case "logout":
            case "exit":
            case "quit":
            case "q":
                logout();
                break;

            default:
                LogUtil.warn("未知命令: " + command + " (输入 help 查看帮助)");
                break;
        }
    }

    /**
     * 处理发送命令
     * 
     * @param args 命令参数
     */
    private void handleSendCommand(String args) {
        String[] parts = args.split("\\s+", 2);
        if (parts.length < 2) {
            LogUtil.warn("用法: send <目标ID> <消息内容>");
            return;
        }

        String targetId = parts[0];
        String content = parts[1];

        clientBiz.sendMessage(targetId, content);
    }

    /**
     * 显示帮助信息
     */
    private void showHelp() {
        System.out.println("\n=== 客户端命令列表 ===");
        System.out.println("help (h)                  - 显示帮助信息");
        System.out.println("send (s) <id> <msg>       - 发送单播消息");
        System.out.println("broadcast (b) <msg>       - 发送广播消息");
        System.out.println("status                    - 显示客户端状态");
        System.out.println("stats                     - 显示统计信息");
        System.out.println("reconnect (r)             - 重新连接");
        System.out.println("logout (q)                - 登出并退出");
    }

    /**
     * 显示客户端状态
     */
    private void showStatus() {
        System.out.println("\n=== 客户端状态 ===");
        System.out.println("客户端ID: " + clientId);
        System.out.println("运行状态: " + (clientBiz.isRunning() ? "运行中" : "已停止"));
        System.out.println("连接状态: " + (clientBiz.isConnected() ? "已连接" : "未连接"));
    }

    /**
     * 显示统计信息
     */
    private void showStatistics() {
        System.out.println("\n" + clientBiz.getStatistics());
    }

    /**
     * 重新连接
     */
    private void reconnect() {
        LogUtil.info("正在重新连接...");
        if (clientBiz.reconnect()) {
            LogUtil.info("重连成功");
        } else {
            LogUtil.error("重连失败");
        }
    }

    /**
     * 登出
     */
    private void logout() {
        LogUtil.info("正在登出...");
        running = false;
        clientBiz.logout();
        LogUtil.info("已退出");
    }

    /**
     * 主函数
     * 
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        ClientApp app = new ClientApp();
        app.start();
    }
}
