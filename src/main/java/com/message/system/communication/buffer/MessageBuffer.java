package com.message.system.communication.buffer;

import com.message.system.common.entity.Message;
import com.message.system.util.LogUtil;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * 消息缓冲区类
 * 实现消息的缓冲存储，提供生产者-消费者模型
 * 缓解网络传输速度差异，支持阻塞式读写
 * 体现操作系统的缓冲区管理和生产者-消费者同步机制
 */
public class MessageBuffer {

    private final LinkedBlockingQueue<Message> buffer; // 阻塞队列
    private final int capacity; // 缓冲区容量
    private final String name; // 缓冲区名称（用于日志）

    /**
     * 构造方法（默认容量100）
     */
    public MessageBuffer() {
        this(100, "MessageBuffer");
    }

    /**
     * 构造方法（指定容量）
     * 
     * @param capacity 缓冲区容量
     */
    public MessageBuffer(int capacity) {
        this(capacity, "MessageBuffer");
    }

    /**
     * 构造方法（指定容量和名称）
     * 
     * @param capacity 缓冲区容量
     * @param name     缓冲区名称
     */
    public MessageBuffer(int capacity, String name) {
        this.capacity = capacity;
        this.name = name;
        this.buffer = new LinkedBlockingQueue<>(capacity);
        LogUtil.debug("消息缓冲区已创建: " + name + " (容量: " + capacity + ")");
    }

    /**
     * 放入消息（阻塞）
     * 如果缓冲区已满，会阻塞等待直到有空间
     * 
     * @param message 消息对象
     * @throws InterruptedException 如果等待被中断
     */
    public void put(Message message) throws InterruptedException {
        if (message == null) {
            LogUtil.warn(name + ": 尝试放入null消息");
            return;
        }

        buffer.put(message);
        LogUtil.debug(name + ": 消息已放入缓冲区 (当前: " + buffer.size() + "/" + capacity + ")");
    }

    /**
     * 取出消息（阻塞）
     * 如果缓冲区为空，会阻塞等待直到有消息
     * 
     * @return 消息对象
     * @throws InterruptedException 如果等待被中断
     */
    public Message take() throws InterruptedException {
        Message message = buffer.take();
        LogUtil.debug(name + ": 消息已从缓冲区取出 (剩余: " + buffer.size() + "/" + capacity + ")");
        return message;
    }

    /**
     * 放入消息（带超时）
     * 如果缓冲区已满，等待指定时间后返回
     * 
     * @param message 消息对象
     * @param timeout 超时时间
     * @param unit    时间单位
     * @return true表示成功放入，false表示超时
     * @throws InterruptedException 如果等待被中断
     */
    public boolean offer(Message message, long timeout, TimeUnit unit) throws InterruptedException {
        if (message == null) {
            LogUtil.warn(name + ": 尝试放入null消息");
            return false;
        }

        boolean success = buffer.offer(message, timeout, unit);
        if (success) {
            LogUtil.debug(name + ": 消息已放入缓冲区 (当前: " + buffer.size() + "/" + capacity + ")");
        } else {
            LogUtil.warn(name + ": 放入消息超时");
        }
        return success;
    }

    /**
     * 取出消息（带超时）
     * 如果缓冲区为空，等待指定时间后返回
     * 
     * @param timeout 超时时间
     * @param unit    时间单位
     * @return 消息对象，超时返回null
     * @throws InterruptedException 如果等待被中断
     */
    public Message poll(long timeout, TimeUnit unit) throws InterruptedException {
        Message message = buffer.poll(timeout, unit);
        if (message != null) {
            LogUtil.debug(name + ": 消息已从缓冲区取出 (剩余: " + buffer.size() + "/" + capacity + ")");
        } else {
            LogUtil.debug(name + ": 取出消息超时");
        }
        return message;
    }

    /**
     * 尝试放入消息（非阻塞）
     * 如果缓冲区已满，立即返回false
     * 
     * @param message 消息对象
     * @return true表示成功放入，false表示缓冲区已满
     */
    public boolean tryOffer(Message message) {
        if (message == null) {
            LogUtil.warn(name + ": 尝试放入null消息");
            return false;
        }

        boolean success = buffer.offer(message);
        if (success) {
            LogUtil.debug(name + ": 消息已放入缓冲区 (当前: " + buffer.size() + "/" + capacity + ")");
        } else {
            LogUtil.warn(name + ": 缓冲区已满，无法放入消息");
        }
        return success;
    }

    /**
     * 尝试取出消息（非阻塞）
     * 如果缓冲区为空，立即返回null
     * 
     * @return 消息对象，缓冲区为空返回null
     */
    public Message tryPoll() {
        Message message = buffer.poll();
        if (message != null) {
            LogUtil.debug(name + ": 消息已从缓冲区取出 (剩余: " + buffer.size() + "/" + capacity + ")");
        }
        return message;
    }

    /**
     * 查看队首消息（不移除）
     * 
     * @return 队首消息，缓冲区为空返回null
     */
    public Message peek() {
        return buffer.peek();
    }

    /**
     * 获取缓冲区当前大小
     * 
     * @return 当前消息数量
     */
    public int size() {
        return buffer.size();
    }

    /**
     * 检查缓冲区是否为空
     * 
     * @return true表示为空，false表示不为空
     */
    public boolean isEmpty() {
        return buffer.isEmpty();
    }

    /**
     * 检查缓冲区是否已满
     * 
     * @return true表示已满，false表示未满
     */
    public boolean isFull() {
        return buffer.size() >= capacity;
    }

    /**
     * 获取剩余容量
     * 
     * @return 剩余可用空间
     */
    public int remainingCapacity() {
        return buffer.remainingCapacity();
    }

    /**
     * 清空缓冲区
     * 移除所有消息
     */
    public void clear() {
        int size = buffer.size();
        buffer.clear();
        LogUtil.info(name + ": 缓冲区已清空 (清除了 " + size + " 条消息)");
    }

    /**
     * 获取缓冲区容量
     * 
     * @return 缓冲区容量
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * 获取缓冲区名称
     * 
     * @return 缓冲区名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取缓冲区使用率
     * 
     * @return 使用率（0.0-1.0）
     */
    public double getUsageRate() {
        return (double) buffer.size() / capacity;
    }

    /**
     * 获取缓冲区状态信息
     * 
     * @return 状态信息字符串
     */
    public String getStatus() {
        return String.format("%s: %d/%d (%.1f%% 使用率)",
                name, buffer.size(), capacity, getUsageRate() * 100);
    }

    @Override
    public String toString() {
        return getStatus();
    }
}
