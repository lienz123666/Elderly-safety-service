package com.bishe.mqtt.common;

import lombok.Data;

import java.io.Serializable;

@Data
public class Result<T> implements Serializable {

    private Integer code;    // 状态码 (例如: 200成功, 500失败)
    private String message;  // 提示信息
    private T data;          // 数据主体

    // 私有化构造器，通过静态方法调用
    private Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    // 成功响应 - 无数据
    public static <T> Result<T> success() {
        return new Result<>(200, "操作成功", null);
    }

    // 成功响应 - 有数据
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "操作成功", data);
    }

    // 失败响应
    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    // 默认失败响应
    public static <T> Result<T> error(String message) {
        return new Result<>(500, message, null);
    }
}
