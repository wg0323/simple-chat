package com.simplechat.framework.idempotency;

/**
 * 幂等键状态。
 */
public enum IdempotencyState {

    FIRST_TIME,
    DUPLICATE,
    CONFLICT,
    PAYLOAD_MISMATCH,
    RESULT_TOO_LARGE
}
