package com.cdfeih.ot.java.handler;

import com.cdfeih.ot.java.manager.AbstractWebsocketSessionManager;
import com.cdfeih.ot.java.manager.CollaborativeSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 14:58
 */
@Slf4j
@Component
public class CanvasWebSocketHandler extends AbstractUserWebsocketHandler {
    @Autowired
    private CollaborativeSessionManager sessionManager;
    @Autowired
    private OperationMessageHandler operationHandler;

    // 文本消息
    @Override
    protected void doHandleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        operationHandler.handleMessage(session, message);
    }

    // 二进制消息
    @Override
    protected void doHandleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception {

    }

    // 获取协作会话管理器
    @Override
    protected AbstractWebsocketSessionManager getSessionManager() {
        return sessionManager;
    }
}