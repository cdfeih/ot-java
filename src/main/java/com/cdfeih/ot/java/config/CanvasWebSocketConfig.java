package com.cdfeih.ot.java.config;


import com.cdfeih.ot.java.handler.CanvasWebSocketHandler;
import com.cdfeih.ot.java.handler.WebsocketUserInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 建模环境wbs配置
 *
 * @author hanfei
 * @since 2025/8/28 14:56
 */
@RequiredArgsConstructor
@Configuration
@EnableWebSocket
public class CanvasWebSocketConfig implements WebSocketConfigurer {
    private final CanvasWebSocketHandler canvasWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(canvasWebSocketHandler, "/ws/canvas")
            .addInterceptors(new WebsocketUserInterceptor())
            .setAllowedOrigins("*");
    }
}