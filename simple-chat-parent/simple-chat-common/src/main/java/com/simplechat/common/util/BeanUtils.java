package com.simplechat.common.util;

import cn.hutool.core.bean.BeanUtil;

/**
 * 对象转换工具，统一使用 Hutool 的同名属性拷贝语义。
 */
public final class BeanUtils {

    private BeanUtils() {
    }

    public static <T> T toBean(Object source, Class<T> targetClass) {
        return BeanUtil.copyProperties(source, targetClass);
    }
}
