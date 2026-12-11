package com.simplechat.framework.idempotency;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要 Idempotency-Key 的业务写接口。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {

    /**
     * 幂等作用域，默认使用「类名.方法名」。
     */
    String scope() default "";

    /**
     * 应急开关，常规业务写接口不得关闭。
     */
    boolean enabled() default true;
}
