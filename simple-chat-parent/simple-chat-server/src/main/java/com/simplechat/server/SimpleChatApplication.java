package com.simplechat.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * 应用启动类。
 */
@SpringBootApplication(scanBasePackages = "com.simplechat",
        exclude = UserDetailsServiceAutoConfiguration.class)
public class SimpleChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(SimpleChatApplication.class, args);
    }
}
