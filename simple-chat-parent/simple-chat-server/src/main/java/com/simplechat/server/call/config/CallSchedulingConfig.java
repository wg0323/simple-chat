package com.simplechat.server.call.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 开启通话超时扫描所需的 Spring 定时任务支持。
 */
@Configuration
@EnableScheduling
public class CallSchedulingConfig {
}
