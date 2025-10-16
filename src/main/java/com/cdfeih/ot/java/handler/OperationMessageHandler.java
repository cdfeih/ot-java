package com.cdfeih.ot.java.handler;

import com.cdfeih.ot.java.dto.CanvasMessageDto;
import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.dto.UserContext;
import com.cdfeih.ot.java.dto.UserCursor;
import com.cdfeih.ot.java.manager.CollaborativeSessionManager;
import com.cdfeih.ot.java.manager.EnhancedUndoRedoManager;
import com.cdfeih.ot.java.utils.BeanCopierUtils;
import com.cdfeih.ot.java.utils.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.List;

import static com.baomidou.mybatisplus.core.toolkit.CollectionUtils.isNotEmpty;


/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:12
 */
@RequiredArgsConstructor
@Slf4j
@Component
public class OperationMessageHandler {
    private CollaborativeSessionManager sessionManager;
    private ConflictResolver conflictResolver;
    private EnhancedUndoRedoManager enhancedUndoRedoManager;

    @Autowired
    public OperationMessageHandler(CollaborativeSessionManager sessionManager, ConflictResolver conflictResolver, EnhancedUndoRedoManager enhancedUndoRedoManager) {
        this.sessionManager = sessionManager;
        this.conflictResolver = conflictResolver;
        this.enhancedUndoRedoManager = enhancedUndoRedoManager;
    }

    public void handleMessage(WebSocketSession session, TextMessage message) throws Exception {
        CanvasMessageDto operation = JsonUtils.fromJsonToObj(message.getPayload(), CanvasMessageDto.class);
        Long userId = UserContext.getUserContext().getId();

        switch (operation.getType()) {
            case JOIN_PROJECT:
                // 用户加入项目
                sessionManager.addUserToProjectSession(session, operation.getProjectId(), UserContext.getUserContext());
                break;
            case LEAVE_PROJECT:
                sessionManager.removeUserFromProjectSession(session, operation.getProjectId());
                // 清空用户的撤销重做栈
                enhancedUndoRedoManager.clearUserStacks(userId);
                break;
//            case JOIN_CANVAS:
//                // 用户加入画布
//                sessionManager.addUserToCanvasSession(session, operation.getProjectId(), UserContext.getUserContext());
//                break;
//            case LEAVE_CANVAS:
//                // 用户离开画布
//                sessionManager.removeUserFromCanvasSession(session, operation.getProjectId());
//                // 清空用户的撤销重做栈
//                enhancedUndoRedoManager.clearUserStacks(userId);
//                break;
            case OPERATION_ELEMENT:
                // 处理建模操作
                handleModelingOperation(session, operation);
                break;
            case OPERATION_ELEMENTS:
                // 处理批量操作
                handleBatchOperations(session, operation);
                break;
            case UNDO:
                // 处理撤销请求
                handleUndoRequest(session, operation);
                break;
            case REDO:
                // 处理重做请求
                handleRedoRequest(session, operation);
                break;
            case CURSOR:
                // 处理光标位置更新
                handleCursorPosition(session, operation);
                break;
            default:
                log.error("未知的消息类型: {}", operation.getType());
        }
    }

    private void handleModelingOperation(WebSocketSession session, CanvasMessageDto operation) {
        Long userId = UserContext.getUserContext().getId();
        // 进行冲突检测和解决
        CanvasMessageDto resolvedOperation = conflictResolver.resolveConflicts(operation);
        // 注册操作到历史记录
        conflictResolver.registerOperation(resolvedOperation);
        // 将操作添加到用户的撤销栈
        enhancedUndoRedoManager.addToUndoStack(userId, resolvedOperation);
        // 广播给其他用户
        sessionManager.broadcastOperation(operation.getProjectId(), resolvedOperation.toString(), session);
    }

    /**
     * 处理用户光标位置更新
     *
     * @param session    WebSocket会话
     * @param messageDto 操作消息
     */
    private void handleCursorPosition(WebSocketSession session, CanvasMessageDto messageDto) {
        try {
            JsonNode operation = messageDto.getData().getNewData();
            // 提取光标位置信息
            Long userId = operation.get("userId").asLong();
            double x = operation.get("x").asDouble();
            double y = operation.get("y").asDouble();

            // 创建用户光标对象
            UserCursor userCursor = new UserCursor();
            userCursor.setUserId(userId);
            userCursor.setX(x);
            userCursor.setY(y);
            userCursor.setViewId(messageDto.getProjectId());
            userCursor.setTimestamp(System.currentTimeMillis());

            // 更新用户光标位置缓存
            sessionManager.updateUserCursor(userId, userCursor);

            // 创建广播消息
            String cursorMessage = JsonUtils.fromObjToJson(userCursor);

            // 广播给同一画布的其他用户
            sessionManager.broadcastToCanvas(messageDto.getProjectId(), cursorMessage, session);

        } catch (Exception e) {
            log.error("处理光标位置更新失败: canvasId={}, operation={}", messageDto.getProjectId(), messageDto, e);
        }
    }


    private void handleUndoRequest(WebSocketSession session, CanvasMessageDto operation) {
        // 执行撤销操作
        CanvasMessageDto undoOperation = enhancedUndoRedoManager.performUndo(operation.getUserId());
        // 处理建模操作
        conflictResolver.resolveConflicts(undoOperation);
        if (undoOperation != null) {
            // 广播撤销操作
            sessionManager.broadcastOperation(operation.getProjectId(), JsonUtils.fromObjToJson(undoOperation), session);
        }
    }

    private void handleRedoRequest(WebSocketSession session, CanvasMessageDto operation) {
        // 执行重做操作
        CanvasMessageDto redoOperation = enhancedUndoRedoManager.performRedo(operation.getUserId());
        // 处理建模操作
        conflictResolver.resolveConflicts(redoOperation);
        if (redoOperation != null) {
            // 广播重做操作
            sessionManager.broadcastOperation(operation.getProjectId(), JsonUtils.fromObjToJson(redoOperation), session);
        }
    }

    /**
     * 处理批量操作
     *
     * @param session    WebSocket会话
     * @param messageDto 批量操作消息
     */
    private void handleBatchOperations(WebSocketSession session, CanvasMessageDto messageDto) {
        try {
            List<ElementOperationDto> operationList = messageDto.getDataList();
            if (isNotEmpty(operationList)) {
                // 用于收集需要广播的操作
                List<String> broadcastMessages = new ArrayList<>();

                for (ElementOperationDto operation : operationList) {
                    Long userId = messageDto.getUserId();
                    CanvasMessageDto signeOperation = BeanCopierUtils.copyProperties(messageDto, CanvasMessageDto.class);
                    signeOperation.setData(operation);
                    signeOperation.setDataList(List.of());
                    // 进行冲突检测和解决
                    CanvasMessageDto resolvedOperation = conflictResolver.resolveConflicts(signeOperation);
                    // 将操作添加到用户的撤销栈
                    enhancedUndoRedoManager.addToUndoStack(userId, resolvedOperation);
                    // 注册操作到历史记录
                    conflictResolver.registerOperation(resolvedOperation);
                    // 添加到广播消息列表
                    broadcastMessages.add(resolvedOperation.toString());
                }

                // 一次性广播所有操作
                broadcastBatchOperations(messageDto.getProjectId(), broadcastMessages, session);
            }
        } catch (Exception e) {
            log.error("处理批量操作失败: canvasId={}, operations={}", messageDto.getProjectId(), messageDto, e);
        }
    }

    /**
     * 广播批量操作
     *
     * @param canvasId 画布ID
     * @param messages 消息列表
     * @param sender   发送者会话
     */
    private void broadcastBatchOperations(Long canvasId, List<String> messages, WebSocketSession sender) {
        if (!messages.isEmpty()) {
            // 创建批量操作消息
            String batchMessage = createBatchOperationsMessage(messages);
            sessionManager.broadcastOperation(canvasId, batchMessage, sender);
        }
    }

    /**
     * 创建批量操作消息
     *
     * @param messages 消息列表
     * @return 批量操作消息
     */
    private String createBatchOperationsMessage(List<String> messages) {
        // 根据前后端需要的数据去构建
        StringBuilder batchMessage = new StringBuilder();
        batchMessage.append("{\"type\":\"batch_operations\",\"operations\":[");

        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) {
                batchMessage.append(",");
            }
            batchMessage.append(messages.get(i));
        }

        batchMessage.append("]}");
        return batchMessage.toString();
    }
}
