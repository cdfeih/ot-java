package com.cdfeih.ot.java.manager;


import com.cdfeih.ot.java.dto.CanvasMessageDto;
import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.utils.BeanCopierUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Stack;
import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:16
 */
@Slf4j
@Component
public class UndoRedoManager {
    // 为每个用户维护撤销栈和重做栈
    private final ConcurrentHashMap<Long, Stack<CanvasMessageDto>> userUndoStacks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Stack<CanvasMessageDto>> userRedoStacks = new ConcurrentHashMap<>();

    /**
     * 添加操作到用户的撤销栈
     *
     * @param userId    用户ID
     * @param operation 操作记录
     */
    public void addToUndoStack(Long userId, CanvasMessageDto operation) {
        // 清空重做栈（执行新操作后不能再重做）
        getRedoStack(userId).clear();
        // 添加到撤销栈
        getUndoStack(userId).push(operation);
        // 限制栈大小，防止内存溢出
        maintainStackSizes(userId);
    }

    /**
     * 执行撤销操作
     *
     * @param userId 用户ID
     * @return 需要广播的撤销操作
     */
    public CanvasMessageDto performUndo(Long userId) {
        Stack<CanvasMessageDto> undoStack = getUndoStack(userId);
        if (undoStack.isEmpty()) {
            // 没有可撤销的操作
            return null;
        }

        // 从撤销栈中取出操作
        CanvasMessageDto operationToUndo = undoStack.pop();

        // 创建撤销操作记录
        CanvasMessageDto undoOperation = createUndoOperation(operationToUndo);

        // 将被撤销的操作放入重做栈
        getRedoStack(userId).push(operationToUndo);

        return undoOperation;
    }

    /**
     * 执行重做操作
     *
     * @param userId 用户ID
     * @return 需要广播的重做操作
     */
    public CanvasMessageDto performRedo(Long userId) {
        Stack<CanvasMessageDto> redoStack = getRedoStack(userId);
        if (redoStack.isEmpty()) {
            // 没有可重做的操作
            return null;
        }

        // 从重做栈中取出操作
        CanvasMessageDto operationToRedo = redoStack.pop();

        // 创建重做操作记录
        CanvasMessageDto redoOperation = createRedoOperation(operationToRedo);

        // 将重做的操作放回撤销栈
        getUndoStack(userId).push(operationToRedo);

        return redoOperation;
    }

    /**
     * 创建撤销操作
     */
    private CanvasMessageDto createUndoOperation(CanvasMessageDto originalOperation) {
        CanvasMessageDto undoOperation = BeanCopierUtils.copyProperties(originalOperation, CanvasMessageDto.class);
        // 把新增替换成老值
        ElementOperationDto data = undoOperation.getData();
        data.setNewData(data.getOldData());
        return undoOperation;
    }

    /**
     * 创建重做操作
     */
    private CanvasMessageDto createRedoOperation(CanvasMessageDto originalOperation) {
        CanvasMessageDto redoOperation = BeanCopierUtils.copyProperties(originalOperation, CanvasMessageDto.class);
        // 重做栈 不做任何数据改变，因为重做操作就是需要恢复到新的状态
        return redoOperation;
    }

    /**
     * 获取用户的撤销栈
     */
    private Stack<CanvasMessageDto> getUndoStack(Long userId) {
        return userUndoStacks.computeIfAbsent(userId, k -> new Stack<>());
    }

    /**
     * 获取用户的重做栈
     */
    private Stack<CanvasMessageDto> getRedoStack(Long userId) {
        return userRedoStacks.computeIfAbsent(userId, k -> new Stack<>());
    }

    /**
     * 维护栈大小，防止内存溢出
     */
    private void maintainStackSizes(Long userId) {
        Stack<CanvasMessageDto> undoStack = getUndoStack(userId);
        Stack<CanvasMessageDto> redoStack = getRedoStack(userId);

        // 限制每个栈最多保存100个操作
        int maxSize = 100;
        while (undoStack.size() > maxSize) {
            // 移除最旧的操作
            undoStack.removeFirst();
        }

        while (redoStack.size() > maxSize) {
            // 移除最旧的操作
            redoStack.removeFirst();
        }
    }

    /**
     * 清空用户的撤销和重做栈
     *
     * @param userId 用户ID
     */
    public void clearUserStacks(Long userId) {
        userUndoStacks.remove(userId);
        userRedoStacks.remove(userId);
    }
}
