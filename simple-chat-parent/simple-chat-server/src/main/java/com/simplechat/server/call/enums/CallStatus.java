package com.simplechat.server.call.enums;

import lombok.Getter;

/**
 * 通话状态。
 */
@Getter
public enum CallStatus {

    RINGING(1, "响铃中"),
    ACTIVE(2, "通话中"),
    ENDED(3, "已结束"),
    REJECTED(4, "已拒接"),
    CANCELED(5, "已取消"),
    TIMEOUT(6, "超时未接");

    private final int code;
    private final String description;

    CallStatus(int code, String description) {
        this.code = code;
        this.description = description;
    }
}
