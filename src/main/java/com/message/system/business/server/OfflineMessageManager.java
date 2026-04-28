package com.message.system.business.server;

import com.message.system.common.entity.Message;
import com.message.system.config.SystemConfig;
import com.message.system.util.FileUtil;
import com.message.system.util.LogUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * 离线消息管理类
 * 存储和管理离线消息
 * 使用读写锁保证线程安全
 */
public class OfflineMessageManager {

    private HashMap<String, List<Message>> offlineMessageMap;
    private String storagePath;
    private ReadWriteLock lock;

    public OfflineMessageManager() {
        this.offlineMessageMap = new HashMap<>();
        this.storagePath = SystemConfig.getInstance().getOfflineMsgPath();
        this.lock = new ReentrantReadWriteLock();
    }

    /**
     * 保存离线消息
     */
    public void saveOfflineMessage(String clientId, Message message) {
        lock.writeLock().lock();
        try {
            List<Message> messages = offlineMessageMap.get(clientId);
            if (messages == null) {
                messages = new ArrayList<>();
                offlineMessageMap.put(clientId, messages);
            }
            messages.add(message);
            LogUtil.debug("离线消息已保存: " + clientId);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 获取离线消息
     */
    public Message[] getOfflineMessages(String clientId) {
        lock.readLock().lock();
        try {
            List<Message> messages = offlineMessageMap.get(clientId);
            if (messages == null || messages.isEmpty()) {
                return new Message[0];
            }
            return messages.toArray(new Message[0]);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 清除离线消息
     */
    public void clearOfflineMessages(String clientId) {
        lock.writeLock().lock();
        try {
            offlineMessageMap.remove(clientId);
            LogUtil.debug("离线消息已清除: " + clientId);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 获取离线消息总数
     */
    public int getTotalOfflineMessageCount() {
        lock.readLock().lock();
        try {
            int count = 0;
            for (List<Message> messages : offlineMessageMap.values()) {
                count += messages.size();
            }
            return count;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 持久化到磁盘
     */
    public void persistToDisk() {
        lock.readLock().lock();
        try {
            FileUtil.createDirectory(storagePath);
            FileUtil.writeObject(storagePath + "offline_messages.dat", offlineMessageMap);
            LogUtil.info("离线消息已持久化");
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 从磁盘加载
     */
    @SuppressWarnings("unchecked")
    public void loadFromDisk() {
        String filePath = storagePath + "offline_messages.dat";
        if (FileUtil.exists(filePath)) {
            Object obj = FileUtil.readObject(filePath);
            if (obj instanceof HashMap) {
                offlineMessageMap = (HashMap<String, List<Message>>) obj;
                LogUtil.info("离线消息已加载: " + getTotalOfflineMessageCount() + " 条");
            }
        }
    }
}
