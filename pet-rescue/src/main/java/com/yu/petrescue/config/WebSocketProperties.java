package com.yu.petrescue.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "pet-rescue.websocket")
public class WebSocketProperties {

    /**
     * 浏览器来源白名单，用于 WebSocket 握手阶段校验 Origin。
     * 例如: http://localhost:5173
     */
    private List<String> allowedOrigins = new ArrayList<>();

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }
}
