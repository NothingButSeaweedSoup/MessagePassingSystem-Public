package com.message.system.common.exception;

/**
 * 通信异常类
 * 封装系统中所有的自定义异常
 * 提供统一的异常处理机制
 */
public class CommException extends Exception {
    private String errorCode; // 错误码
    private String errorMsg; // 错误信息

    /**
     * 构造方法
     * 
     * @param errorCode 错误码
     * @param errorMsg  错误信息
     */
    public CommException(String errorCode, String errorMsg) {
        super(errorMsg);
        this.errorCode = errorCode;
        this.errorMsg = errorMsg;
    }

    /**
     * 获取错误码
     * 
     * @return 错误码
     */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * 获取错误信息
     * 
     * @return 错误信息
     */
    public String getErrorMsg() {
        return errorMsg;
    }

    @Override
    public String toString() {
        return "CommException{" +
                "errorCode='" + errorCode + '\'' +
                ", errorMsg='" + errorMsg + '\'' +
                '}';
    }
}
