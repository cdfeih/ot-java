package com.cdfeih.ot.java.manager;

import com.cdfeih.ot.java.dto.CanvasResponseMessageDto;
import com.cdfeih.ot.java.dto.CanvasUserDto;
import com.cdfeih.ot.java.dto.SecurityUser;
import com.cdfeih.ot.java.dto.UserContext;
import com.cdfeih.ot.java.dto.UserCursor;
import com.cdfeih.ot.java.enums.CanvasMessageTypeEnum;
import com.cdfeih.ot.java.handler.ConflictResolver;
import com.cdfeih.ot.java.utils.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:09
 */
@RequiredArgsConstructor
@Slf4j
@Component
public class CollaborativeSessionManager extends AbstractWebsocketSessionManager {
    // 存储项目ID到用户会话的映射
    private final ConcurrentHashMap<Long, Set<WebSocketSession>> projectIdSessions = new ConcurrentHashMap<>();
    // 存储画布ID到用户会话的映射
    private final ConcurrentHashMap<Long, Set<WebSocketSession>> viewSessions = new ConcurrentHashMap<>();
    // 存储用户光标位置
    private final ConcurrentHashMap<Long, UserCursor> userCursors = new ConcurrentHashMap<>();

    private final EnhancedUndoRedoManager undoRedoManager;
    private final ConflictResolver conflictResolver;

    // 用户断链后，清空用户会话数据等
    @Override
    public void removeSessionExtra(WebSocketSession session, Long userId) {
        projectIdSessions.forEach((projectId, userSessionSet) -> {
            userSessionSet.remove(session);
            if (userSessionSet.isEmpty()) {
                projectIdSessions.remove(projectId);
                conflictResolver.clearCanvasMap(projectId);
            }
        });
        userCursors.remove(userId);
        undoRedoManager.clearUserStacks(userId);
    }

    public void addUserToCanvasSession(WebSocketSession session, Long canvasId, SecurityUser user) {
        // 将用户添加到指定画布的协同会话中
        viewSessions.computeIfAbsent(canvasId, k -> ConcurrentHashMap.newKeySet()).add(session);
        // 通知其他用户有新用户加入
        broadcastToCanvas(canvasId, createJoinOrLeaveMessage(user, CanvasMessageTypeEnum.JOIN_CANVAS), session);
    }

    public void addUserToProjectSession(WebSocketSession session, Long projectId, SecurityUser user) {
        projectIdSessions.computeIfAbsent(projectId, k -> ConcurrentHashMap.newKeySet()).add(session);
        broadcastToProject(projectId, createJoinOrLeaveMessage(user, CanvasMessageTypeEnum.JOIN_PROJECT), session);
    }

    public void removeUserFromCanvasSession(WebSocketSession session, Long canvasId) {
        // 从画布协同会话中移除用户
        Set<WebSocketSession> sessions = viewSessions.get(canvasId);
        if (sessions != null) {
            sessions.remove(session);
            // 通知其他用户有用户离开
            SecurityUser user = UserContext.getUserContext();
            if (user != null) {
                // 移除用户光标
                removeUserCursor(user.getId());
                broadcastToCanvas(canvasId, createJoinOrLeaveMessage(user, CanvasMessageTypeEnum.LEAVE_CANVAS), session);
            }
        }
    }

    public void removeUserFromProjectSession(WebSocketSession session, Long projectId) {
        // 从工程协同会话中移除用户
        Set<WebSocketSession> sessions = projectIdSessions.get(projectId);
        if (sessions != null) {
            sessions.remove(session);
            // 通知其他用户有用户离开
            SecurityUser user = UserContext.getUserContext();
            if (user != null) {
                // 移除用户光标
                removeUserCursor(user.getId());
                broadcastToProject(projectId, createJoinOrLeaveMessage(user, CanvasMessageTypeEnum.LEAVE_PROJECT), session);
            }
        }
    }

    public void broadcastOperation(Long canvasId, String operationMessage, WebSocketSession sender) {
        // 广播操作给同一画布的其他用户
        broadcastToCanvas(canvasId, operationMessage, sender);
    }

    @Override
    protected boolean isHeartbeatEnabled() {
        return true;
    }


    /**
     * 创建用户离开画布的通知消息
     *
     * @param user 离开的用户信息
     * @return 格式化的JSON消息字符串
     */
    private String createJoinOrLeaveMessage(SecurityUser user, CanvasMessageTypeEnum typeEnum) {
        CanvasUserDto canvasUser = new CanvasUserDto();
        canvasUser.setUserId(user.getId());
        canvasUser.setDisplayName(user.getDisplayName());

        CanvasResponseMessageDto canvasResponseMessageDto = new CanvasResponseMessageDto();
        canvasResponseMessageDto.setType(typeEnum);
        canvasResponseMessageDto.setData(JsonUtils.fromObjToJson(canvasUser));
        // 创建用户加入消息，包含必要的用户信息
        return JsonUtils.fromObjToJson(canvasResponseMessageDto);

    }

    /**
     * 向指定画布上的所有用户广播消息
     *
     * @param canvasId 画布ID
     * @param message  要广播的消息
     * @param sender   发送者会话，不会向发送者自己广播消息
     */
    public void broadcastToCanvas(Long canvasId, String message, WebSocketSession sender) {
        Set<WebSocketSession> sessions = viewSessions.get(canvasId);
        if (sessions != null && !sessions.isEmpty()) {
            // 收集需要发送消息的会话，避免在迭代过程中修改集合
            List<WebSocketSession> validSessions = new ArrayList<>();
            for (WebSocketSession session : sessions) {
                if (session.isOpen() && !session.equals(sender)) {
                    validSessions.add(session);
                }
            }

            // 使用并行处理提高发送效率，但限制并发数
            validSessions.parallelStream()
                .forEach(session -> {
                    try {
                        session.sendMessage(new TextMessage(message));
                    } catch (Exception e) {
                        log.error("Failed to send message to session: {}", session.getId(), e);
                        // 不在迭代过程中直接移除，避免并发修改异常
                    }
                });

            // 清理已关闭的会话（在单独的迭代中进行）
            sessions.removeIf(session -> !session.isOpen());
        }
    }

    protected void broadcastToProject(Long projectId, String message, WebSocketSession sender) {
        Set<WebSocketSession> sessions = projectIdSessions.get(projectId);
        if (sessions != null && !sessions.isEmpty()) {
            // 收集需要发送消息的会话，避免在迭代过程中修改集合
            List<WebSocketSession> validSessions = new ArrayList<>();
            for (WebSocketSession session : sessions) {
                if (session.isOpen() && !session.equals(sender)) {
                    validSessions.add(session);
                }
            }

            // 使用并行处理提高发送效率，但限制并发数
            validSessions.parallelStream()
                .forEach(session -> {
                    try {
                        session.sendMessage(new TextMessage(message));
                    } catch (Exception e) {
                        log.error("Failed to send message to session: {}", session.getId(), e);
                        // 不在迭代过程中直接移除，避免并发修改异常
                    }
                });

            // 清理已关闭的会话（在单独的迭代中进行）
            sessions.removeIf(session -> !session.isOpen());
        }
    }

    /**
     * 更新用户光标位置
     *
     * @param userId     用户ID
     * @param userCursor 用户光标信息
     */
    public void updateUserCursor(Long userId, UserCursor userCursor) {
        userCursors.put(userId, userCursor);
    }

    /**
     * 获取用户光标位置
     *
     * @param userId 用户ID
     * @return 用户光标信息
     */
    public UserCursor getUserCursor(Long userId) {
        return userCursors.get(userId);
    }

    /**
     * 移除用户光标位置（用户离开时调用）
     *
     * @param userId 用户ID
     */
    public void removeUserCursor(Long userId) {
        if (userId != null) {
            userCursors.remove(userId);
        }
    }

}