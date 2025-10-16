package com.cdfeih.ot.java.handler;

import com.cdfeih.ot.java.dto.SecurityUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * @author tangzili
 * @since 2025/6/25 15:35
 */
@Slf4j
@Component
public class WebsocketUserInterceptor implements HandshakeInterceptor {
    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) {
        // 实际场景 应该从token中获取实时用户信息
        SecurityUser securityUser = new SecurityUser();
        attributes.put("user", securityUser);
        response.getHeaders().add("Sec-WebSocket-Protocol", "Bearer");
        return true;
    }


    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {
    }
}
