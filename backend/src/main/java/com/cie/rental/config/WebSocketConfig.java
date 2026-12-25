package com.cie.rental.config;

import com.cie.rental.ai.AiWebSocketHandler;
import com.cie.rental.ai.AiWebSocketHandshakeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 注册智能客服 WebSocket 端点：/api/ws/ai?token=JWT
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final AiWebSocketHandler aiWebSocketHandler;
    private final AiWebSocketHandshakeInterceptor aiWebSocketHandshakeInterceptor;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(aiWebSocketHandler, "/api/ws/ai")
                .addInterceptors(aiWebSocketHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
