package com.message.system.util;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 线程工具类
 * 提供线程池创建、管理和线程操作的通用方法
 * 统一管理系统的线程资源
 * 所有方法为静态方法，无需创建实例
 */
public class ThreadUtil {

    /**
     * 私有构造方法，防止实例化
     */
    private ThreadUtil() {
    }

    /**
     * 创建固定大小的线程池（带自定义名称）
     * 
     * @param size       线程池大小
     * @param namePrefix 线程名称前缀
     * @return ExecutorService线程池
     */
    public static ExecutorService createFixedThreadPool(int size, String namePrefix) {
        return Executors.newFixedThreadPool(size, new NamedThreadFactory(namePrefix));
    }

    /**
     * 优雅关闭线程池
     * 先调用shutdown()停止接收新任务，等待已有任务完成
     * 如果超时则强制关闭
     * 
     * @param executor 线程池
     */
    public static void shutdown(ExecutorService executor) {
        shutdown(executor, 5, TimeUnit.SECONDS);
    }

    /**
     * 优雅关闭线程池（带超时时间）
     * 
     * @param executor 线程池
     * @param timeout  超时时间
     * @param unit     时间单位
     */
    public static void shutdown(ExecutorService executor, long timeout, TimeUnit unit) {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(timeout, unit)) {
                    LogUtil.warn("线程池未能在指定时间内关闭，强制关闭");
                    executor.shutdownNow();
                    if (!executor.awaitTermination(timeout, unit)) {
                        LogUtil.error("线程池无法关闭");
                    }
                }
                LogUtil.info("线程池已成功关闭");
            } catch (InterruptedException e) {
                LogUtil.error("关闭线程池时被中断", e);
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 立即关闭线程池
     * 尝试停止所有正在执行的任务，不再处理等待队列中的任务
     * 
     * @param executor 线程池
     */
    public static void shutdownNow(ExecutorService executor) {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
            LogUtil.info("线程池已强制关闭");
        }
    }

    /**
     * 让当前线程休眠指定时间
     * 封装Thread.sleep()并处理中断异常
     * 
     * @param millis 休眠时间（毫秒）
     */
    public static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            LogUtil.warn("线程休眠被中断");
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 让当前线程休眠指定时间
     * 
     * @param duration 休眠时长
     * @param unit     时间单位
     */
    public static void sleep(long duration, TimeUnit unit) {
        sleep(unit.toMillis(duration));
    }

    /**
     * 创建并启动一个新线程
     * 
     * @param runnable   要执行的任务
     * @param threadName 线程名称
     * @return 创建的线程对象
     */
    public static Thread startThread(Runnable runnable, String threadName) {
        Thread thread = new Thread(runnable, threadName);
        thread.start();
        LogUtil.debug("启动线程: " + threadName);
        return thread;
    }

    /**
     * 创建并启动一个守护线程
     * 守护线程会在所有非守护线程结束后自动结束
     * 
     * @param runnable   要执行的任务
     * @param threadName 线程名称
     * @return 创建的线程对象
     */
    public static Thread startDaemonThread(Runnable runnable, String threadName) {
        Thread thread = new Thread(runnable, threadName);
        thread.setDaemon(true);
        thread.start();
        LogUtil.debug("启动守护线程: " + threadName);
        return thread;
    }

    /**
     * 等待线程结束
     * 
     * @param thread 要等待的线程
     */
    public static void join(Thread thread) {
        try {
            thread.join();
        } catch (InterruptedException e) {
            LogUtil.warn("等待线程结束时被中断");
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 等待线程结束（带超时）
     * 
     * @param thread  要等待的线程
     * @param timeout 超时时间
     * @param unit    时间单位
     */
    public static void join(Thread thread, long timeout, TimeUnit unit) {
        try {
            thread.join(unit.toMillis(timeout));
        } catch (InterruptedException e) {
            LogUtil.warn("等待线程结束时被中断");
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 获取当前线程名称
     * 
     * @return 当前线程名称
     */
    public static String getCurrentThreadName() {
        return Thread.currentThread().getName();
    }

    /**
     * 获取当前活动线程数
     * 
     * @return 活动线程数
     */
    public static int getActiveThreadCount() {
        return Thread.activeCount();
    }

    /**
     * 自定义线程工厂
     * 用于创建带有自定义名称的线程，便于调试和监控
     */
    private static class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        public NamedThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, namePrefix + "-" + threadNumber.getAndIncrement());
            // 设置为非守护线程
            if (thread.isDaemon()) {
                thread.setDaemon(false);
            }
            // 设置为正常优先级
            if (thread.getPriority() != Thread.NORM_PRIORITY) {
                thread.setPriority(Thread.NORM_PRIORITY);
            }
            return thread;
        }
    }
}
