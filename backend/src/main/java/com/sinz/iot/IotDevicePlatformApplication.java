package com.sinz.iot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * IoT 设备平台启动类。
 *
 * <p>本项目演示智能硬件后端的核心能力：PCBA 身份认证、设备上线保活、设备影子、OTA 灰度升级、
 * 设备审计日志以及网页版硬件模拟器。</p>
 */
@EnableScheduling
@SpringBootApplication
public class IotDevicePlatformApplication {

    /**
     * Spring Boot 应用入口。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(IotDevicePlatformApplication.class, args);
    }
}
