# 💬 基于网络的消息传递系统

> 一个用Java实现的TCP Socket消息系统，展示操作系统核心概念的实战项目
- 操作系统课程设计 · 2026 年 3 月

## 🎯 这是什么？

这是一个完整的客户端-服务端消息传递系统，就像微信、QQ那样，但更简单直接。你可以：
- 多个客户端同时在线聊天
- 发送私聊消息（单播）
- 发送群发消息（广播）
- 离线消息自动保存，上线后推送
- 心跳保活，断线自动重连

## ✨ 亮点功能

- **🔥 实时通信**: 基于TCP Socket的长连接，消息秒到
- **💪 多线程**: 每个客户端独立线程处理，互不干扰
- **🔒 线程安全**: ConcurrentHashMap + LinkedBlockingQueue，并发无压力
- **📦 消息缓冲**: 生产者-消费者模型，收发分离
- **💓 心跳检测**: 30秒一次心跳，60秒超时自动重连
- **📮 离线消息**: 不在线？没关系，消息帮你存着
- **🎨 彩色日志**: 不同级别不同颜色，一眼看懂

## 🏗️ 架构设计

```
应用层 (Application)     ← 命令行交互界面
    ↓
业务层 (Business)        ← 登录、消息路由、客户端管理
    ↓
通信层 (Communication)   ← 编解码、收发、心跳、缓冲
    ↓
网络层 (Network)         ← TCP Socket连接管理
    ↓
配置层 + 工具层 + 公共层  ← 基础设施
```

七层架构，职责清晰，想改哪层改哪层。

## 🚀 快速开始

### 1. 配置文件准备

首次使用需要创建配置文件：

```bash
# 复制默认配置到项目根目录
copy src\main\resources\client-config.json client-config.json
copy src\main\resources\server-config.json server-config.json
```

然后根据实际情况修改配置文件中的服务器地址和端口。

> 💡 配置文件加载优先级：根目录配置 > resources默认配置

### 2. 编译项目

```bash
mvn compile
```

### 3. 启动服务端

**方式一：使用批处理脚本（推荐）**
```bash
start-server.bat
```

**方式二：手动启动**
```bash
java -Dfile.encoding=UTF-8 -cp target/classes com.message.system.application.server.ServerApp
```

看到这个就成功了：
```
=== 消息传递系统 - 服务端 ===
[INFO] 已加载外部配置文件: server-config.json
[INFO] 服务端Socket初始化成功，监听端口: 8888
[INFO] 服务端启动成功
```

### 4. 启动客户端（可以开多个）

**方式一：使用批处理脚本（推荐）**
```bash
start-client.bat
```

**方式二：手动启动**
```bash
java -Dfile.encoding=UTF-8 -cp target/classes com.message.system.application.client.ClientApp
```

输入你的ID（比如"张三"），然后就可以开始聊天了！

## 🎮 使用指南

### 服务端命令

```
help (h)           - 看看有啥命令
status (s)         - 服务器状态如何
clients (c)        - 谁在线？
stats              - 详细统计信息
broadcast (b) <消息> - 给所有人发系统通知
kick (k) <ID>      - 踢人（慎用😈）
stop (q)           - 关服务器
```

### 客户端命令

```
help (h)              - 帮助信息
send (s) <ID> <消息>   - 给某人发私聊
broadcast (b) <消息>   - 群发消息
status                - 我的状态
stats                 - 我的统计数据
reconnect (r)         - 手动重连
logout (q)            - 退出登录
```

## 💡 使用示例

### 场景1：私聊

```
Client> send 李四 在吗？
[INFO] 消息已发送

# 李四那边会看到：
[张三 -> 你]: 在吗？
```

### 场景2：群发

```
Client> broadcast 大家好！
[INFO] 消息已发送

# 所有在线的人都会收到：
[广播 - 张三]: 大家好！
```

### 场景3：离线消息

1. 张三给李四发消息，但李四不在线
2. 消息自动保存到服务器
3. 李四上线后，自动收到所有离线消息

## 🔧 配置说明

系统支持通过JSON配置文件灵活配置

### 配置文件位置

- **默认配置模板**: `src/main/resources/*.json`
- **实际使用配置**: 项目根目录 `*.json`

### 服务端配置 (server-config.json)

```json
{
    "port": 8888,                    // 监听端口
    "maxConnections": 100,           // 最大连接数
    "enableOfflineMsg": true,        // 启用离线消息
    "enableStatistics": true,        // 启用统计功能
    "enableHeartbeat": true,         // 启用心跳检测
    "corePoolSize": 10,              // 线程池核心线程数
    "maxPoolSize": 50,               // 线程池最大线程数
    "heartbeatInterval": 30000,      // 心跳间隔(毫秒)
    "heartbeatTimeout": 60000        // 心跳超时(毫秒)
}
```

### 客户端配置 (client-config.json)

```json
{
    "serverIp": "localhost",         // 服务器地址
    "serverPort": 8888,              // 服务器端口
    "autoReconnect": true,           // 自动重连
    "reconnectInterval": 5000,       // 重连间隔(毫秒)
    "maxReconnectTimes": 5,          // 最大重连次数
    "enableHeartbeat": true          // 启用心跳
}
```

## 📊 项目数据

- **代码行数**: 5000+ 行
- **Java文件**: 30 个
- **设计模式**: 单例、工厂、观察者、策略、回调
- **并发工具**: ConcurrentHashMap、LinkedBlockingQueue、线程池
- **网络协议**: TCP Socket (BIO模式)

## 🎓 学到什么？

这个项目覆盖了操作系统课程的核心知识点：

### 进程与线程
- 服务端为每个客户端创建独立处理线程
- 客户端收发线程分离
- 线程池管理（避免线程爆炸💥）

### 同步与互斥
- ConcurrentHashMap管理在线客户端（线程安全）
- synchronized保证单例模式的线程安全
- 读写锁保护离线消息

### 生产者-消费者
- MessageBuffer实现经典的生产者-消费者模型
- 发送线程是消费者，业务逻辑是生产者
- LinkedBlockingQueue自动处理同步

### 网络I/O
- TCP Socket三次握手
- ServerSocket监听和accept
- 输入输出流的阻塞读写

### 资源管理
- Socket连接池管理
- 线程池复用
- 优雅关闭和资源释放

## 🐛 常见问题

**Q: 端口被占用怎么办？**  
A: 改配置文件的端口号，或者找到占用的进程kill掉

**Q: 客户端连不上服务器？**  
A: 检查服务器是否启动，防火墙是否放行8888端口

**Q: 消息发不出去？**  
A: 看看对方ID是否正确，对方是否在线

**Q: 程序卡住了？**  
A: Ctrl+C强制退出，或者用stop/logout命令优雅退出

## 👨‍💻 作者

~~一条名为海菜汤的咸鱼~~

> 注：本项目开发于私有仓库，公开时因隐私保护需要重新整理提交，故 commit 历史显示为最终版本。