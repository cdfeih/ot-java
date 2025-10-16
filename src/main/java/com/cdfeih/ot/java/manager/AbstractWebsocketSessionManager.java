package com.cdfeih.ot.java.manager;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * websocket session 管理基类
 *
 * @author tangzili
 * @since 2025/6/24 11:27
 */
@Slf4j
@Component
public abstract class AbstractWebsocketSessionManager implements InitializingBean, DisposableBean {

    private final ConcurrentHashMap<Long, WebSocketSession> userSessionMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> sessionUserIdMap = new ConcurrentHashMap<>();

    // Session最后活跃时间跟踪
    private final Map<WebSocketSession, Long> lastPongTimes = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatScheduler = Executors.newSingleThreadScheduledExecutor();
    private final ScheduledExecutorService timeoutCheckScheduler = Executors.newSingleThreadScheduledExecutor();
    //默认心跳发送间隔 毫秒
    private static final long DEFAULT_HEARTBEAT_PERIOD = 180_000;
    //默认session超时时间 毫秒
    private static final long DEFAULT_SESSION_TIMEOUT = DEFAULT_HEARTBEAT_PERIOD * 4;

    protected long getHeartbeatPeriod() {
        return DEFAULT_HEARTBEAT_PERIOD;
    }

    protected long getSessionTimeout() {
        return DEFAULT_SESSION_TIMEOUT;
    }

    @Override
    public void afterPropertiesSet() {
        if (isHeartbeatEnabled()) {
            log.info("websocket heartbeat enabled, heartbeat period: {} ms, session timeout: {} ms", getHeartbeatPeriod(), getSessionTimeout());
            heartbeatScheduler.scheduleAtFixedRate(this::sendHeartbeat, getHeartbeatPeriod(), getHeartbeatPeriod(), TimeUnit.MILLISECONDS);
            timeoutCheckScheduler.scheduleAtFixedRate(this::removeAndCloseTimeoutSession, getSessionTimeout(), getHeartbeatPeriod(), TimeUnit.MILLISECONDS);
        }
    }

    @Override
    public void destroy() {
        heartbeatScheduler.shutdown();
        timeoutCheckScheduler.shutdown();
    }

    /**
     * 添加session
     *
     * @param session session
     * @param userId  用户id
     */
    public void addSession(Long userId, WebSocketSession session) {
        WebSocketSession oldSession = userSessionMap.get(userId);
        userSessionMap.put(userId, session);
        sessionUserIdMap.put(session.getId(), userId);
        log.info("用户上线, session id: {}, user id: {}", session.getId(), userId);
        // 关闭旧连接
        if (oldSession != null && oldSession.isOpen()) {
            try {
                oldSession.close();
            } catch (IOException ioe) {
                // 忽略异常
                log.warn("Failed to close old session: {}", oldSession.getId(), ioe);
            }
        }
    }

    /**
     * 移除session
     *
     * @param session session
     */
    public void removeSession(WebSocketSession session) {
        Long userId = sessionUserIdMap.get(session.getId());
        if (userId != null) {
            removeSessionExtra(session, userId);
            userSessionMap.remove(userId);
            sessionUserIdMap.remove(session.getId());
            lastPongTimes.remove(session);
            log.info("用户下线, session id: {}, user id: {}", session.getId(), userId);
        } else {
            log.warn("忽略移除session操作，session 用户关系 已解绑, session id: {}", session.getId());
        }


    }

    /**
     * 执行额外的移除逻辑
     *
     * @param session 会话session
     * @param userId  用户id
     */
    public abstract void removeSessionExtra(WebSocketSession session, Long userId);

    /**
     * 批量发送消息给指定用户
     *
     * @param userId  用户id
     * @param message 消息
     */
    public void sendMessage(Long userId, WebSocketMessage<?> message) {
        WebSocketSession session = getSessionByUserId(userId);
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(message);
                log.info("Message sent to user: {}, message: {}", userId, message.getPayload());
            } catch (Exception e) {
                // 记录日志
                log.error("Failed to send message to user: {}, message: {} ", userId, message.getPayload(), e);
                // 抛出异常
                throw new RuntimeException("Failed to send message to user: " + userId, e);
            }
        }
    }

    public WebSocketSession getSessionByUserId(Long userId) {
        return userSessionMap.get(userId);
    }

    /**
     * 判断用户是否在线
     *
     * @param userId 用户id
     * @return 是否在线
     */
    public boolean isUserOnline(Long userId) {
        return userSessionMap.containsKey(userId) && userSessionMap.get(userId).isOpen();
    }


    /**
     * 更新活跃时间
     *
     * @param session
     */
    public void recordPong(WebSocketSession session) {
        lastPongTimes.put(session, System.currentTimeMillis());
    }


    /**
     * 发送心跳包
     */
    private void sendHeartbeat() {
        for (WebSocketSession session : userSessionMap.values()) {
            try {
                session.sendMessage(new PingMessage());
            } catch (Exception e) {
                log.info("Failed to send heartbeat message to session: {}", session.getId(), e);
            }
        }
    }


    /**
     * 检查并移除关闭超时的session
     */
    private void removeAndCloseTimeoutSession() {
        long now = System.currentTimeMillis();
        List<WebSocketSession> sessionsToClose = lastPongTimes.entrySet().stream()
                .filter(entry -> now - entry.getValue() > getSessionTimeout()).map(Map.Entry::getKey).collect(Collectors.toList());
        sessionsToClose.forEach(session -> {
            //心跳检测超时日志
            log.info("timout session: {}, userId: {}", session.toString(), sessionUserIdMap.get(session.getId()));
            removeSession(session);
            try {
                if (session.isOpen()) {
                    session.close();
                }
            } catch (IOException ignored) {
                // 忽略异常
                log.info("Failed to close session: {}", session.getId(), ignored);
            }
        });
    }

    /**
     * 检查是否开启心跳检测
     *
     * @return 是否开启心跳检测
     */
    protected abstract boolean isHeartbeatEnabled();
}
