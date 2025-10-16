package com.cdfeih.ot.java.handler;

import com.cdfeih.ot.java.dto.SecurityUser;
import com.cdfeih.ot.java.dto.UserContext;
import com.cdfeih.ot.java.manager.AbstractWebsocketSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;


/**
 * 系统通知websocket
 *
 * @author tangzili
 * @since 2025/6/24 11:27
 */
@Slf4j
@Component
public abstract class AbstractUserWebsocketHandler extends AbstractWebSocketHandler {

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        try {
            SecurityUser user = getUser(session);
            UserContext.setUserContext(user);
            log.info("websocket Connection established, session id: {}", session.getId());
            getSessionManager().addSession(user.getId(), session);
            getSessionManager().recordPong(session);
            doAfterConnectionEstablished(session);
        } finally {
            UserContext.remove();
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.info("连接异常，sessionId:{}", session.getId(), exception);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("websocket Connection closed, session id: {}", session.getId());
        getSessionManager().removeSession(session);
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        log.info("收到心跳pong消息，sessionId:{}，消息内容：{}", session.getId(), message.getPayload());
        getSessionManager().recordPong(session);
    }


    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        log.info("文本消息：sessionId:{}， 消息内容：{}", session.getId(), message.getPayload());
        try {
            SecurityUser user = getUser(session);
            UserContext.setUserContext(user);
            getSessionManager().recordPong(session);
            doHandleTextMessage(session, message);
        } finally {
            UserContext.remove();
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception {
        log.info("二进制消息：sessionId:{}， 消息内容：{}", session.getId(), message.getPayload());
        try {
            SecurityUser user = getUser(session);
            UserContext.setUserContext(user);
            getSessionManager().recordPong(session);
            doHandleBinaryMessage(session, message);
        } finally {
            UserContext.remove();
        }
    }


    protected SecurityUser getUser(WebSocketSession session) {
        SecurityUser user = (SecurityUser) session.getAttributes().get("user");
        return user;
    }

    protected void doAfterConnectionEstablished(WebSocketSession session) {
        //子类重写
    }

    protected abstract void doHandleTextMessage(WebSocketSession session, TextMessage message) throws Exception;

    protected abstract void doHandleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception;

    /**
     * 获取session管理器
     *
     * @return session管理器
     */
    protected abstract AbstractWebsocketSessionManager getSessionManager();


}
