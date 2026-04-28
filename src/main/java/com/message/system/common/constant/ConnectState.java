package com.message.system.common.constant;

public enum ConnectState {
    DISCONNECTED, // 未连接
    CONNECTING, // 正在连接
    CONNECTED, // 已连接
    DISCONNECTING, // 正在断开连接
    RECONNECTING // 正在重新连接
}
