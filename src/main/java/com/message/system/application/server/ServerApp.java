package com.message.system.application.server;

import com.message.system.business.server.ServerBiz;
import com.message.system.config.SystemConfig;
import com.message.system.util.LogUtil;

import java.util.Scanner;

/**
 * 服务端应用程序入口
 * 提供命令行交互界面，管理服务端的启动、停止和状态查询
 */
public class ServerApp {

    private ServerBiz serverBiz;
    private volatile boolean running;

    /**
     * 构造方法
     */
    public ServerApp() {
        this.serverBiz = new ServerBiz();
        this.running = false;
    }

    /**
     * 启动服务端应用
     */
    public void start() {
        LogUtil.info("=== 消息传递系统 - 服务端 ===");

        // 启动服务端业务层
        try {
            serverBiz.start();
            running = true;
        } catch (Exception e) {
            LogUtil.error("服务端启动失败", e);
            return;
        }

        // 显示帮助信息
        showHelp();

        // 启动命令行交互
        startCommandLine();
    }

    /**
     * 启动命令行交互
     */
    private void startCommandLine() {
        Scanner scanner = new Scanner(System.in);

        while (running) {
            System.out.print("\nServer> ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            handleCommand(input);
        }

        scanner.close();
    }

    /**
     * 处理命令
     * 
     * @param input 用户输入
     */
    private void handleCommand(String input) {
        String[] parts = input.split("\\s+");
        String command = parts[0].toLowerCase();

        switch (command) {
            case "help":
            case "h":
                showHelp();
                break;

            case "status":
            case "s":
                showStatus();
                break;

            case "clients":
            case "c":
                showClients();
                break;

            case "stats":
                showStatistics();
                break;

            case "broadcast":
            case "b":
                if (parts.length < 2) {
                    LogUtil.warn("用法: broadcast <消息内容>");
                } else {
                    String content = input.substring(command.length()).trim();
                    serverBiz.broadcastSystemMessage(content);
                }
                break;

            case "kick":
            case "k":
                if (parts.length < 2) {
                    LogUtil.warn("用法: kick <客户端ID>");
                } else {
                    serverBiz.kickClient(parts[1]);
                }
                break;

            case "stop":
            case "exit":
            case "quit":
            case "q":
                stopServer();
                break;

            default:
                LogUtil.warn("未知命令: " + command + " (输入 help 查看帮助)");
                break;
        }
    }

    /**
     * 显示帮助信息
     */
    private void showHelp() {
        System.out.println("\n=== 服务端命令列表 ===");
        System.out.println("help (h)           - 显示帮助信息");
        System.out.println("status (s)         - 显示服务端状态");
        System.out.println("clients (c)        - 显示在线客户端列表");
        System.out.println("stats              - 显示统计信息");
        System.out.println("broadcast (b) <msg>- 发送系统广播消息");
        System.out.println("kick (k) <id>      - 踢出指定客户端");
        System.out.println("stop (q)           - 停止服务端");
    }

    /**
     * 显示服务端状态
     */
    private void showStatus() {
        SystemConfig config = SystemConfig.getInstance();
        System.out.println("\n=== 服务端状态 ===");
        System.out.println("运行状态: " + (serverBiz.isRunning() ? "运行中" : "已停止"));
        System.out.println("监听端口: " + config.getPort());
        System.out.println("在线客户端: " + serverBiz.getOnlineClientCount() + " 个");
    }

    /**
     * 显示在线客户端列表
     */
    private void showClients() {
        System.out.println("\n=== 在线客户端列表 ===");
        String clientList = serverBiz.getClientList();
        if (clientList.isEmpty()) {
            System.out.println("当前没有在线客户端");
        } else {
            System.out.println(clientList);
        }
    }

    /**
     * 显示统计信息
     */
    private void showStatistics() {
        System.out.println("\n" + serverBiz.getStatistics());
    }

    /**
     * 停止服务端
     */
    private void stopServer() {
        LogUtil.info("正在停止服务端...");
        running = false;
        serverBiz.stop();
        LogUtil.info("服务端已停止");
    }

    /**
     * 主函数
     * 
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        ServerApp app = new ServerApp();
        app.start();
    }
}
