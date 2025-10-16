package com.cdfeih.ot.java.manager;

import com.cdfeih.ot.java.dto.CanvasMessageDto;
import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.enums.CanvasMessageTypeEnum;
import com.cdfeih.ot.java.enums.OperactionActionEnum;
import com.cdfeih.ot.java.utils.BeanCopierUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 增强版撤销重做管理器
 * 提供操作合并和压缩功能，优化内存使用和用户体验
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 16:30
 */
@Slf4j
@Component
public class EnhancedUndoRedoManager {
    // 为每个用户维护撤销栈和重做栈
    private final ConcurrentHashMap<Long, Deque<CanvasMessageDto>> userUndoStacks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Deque<CanvasMessageDto>> userRedoStacks = new ConcurrentHashMap<>();

    // 操作合并时间窗口（毫秒）1秒内相似操作可合并
    private static final long MERGE_TIME_WINDOW = 1000;
    // 栈最大大小
    private static final int MAX_STACK_SIZE = 1000;

    /**
     * 添加操作到用户的撤销栈
     * 在添加前尝试合并操作
     *
     * @param userId    用户ID
     * @param operation 操作记录
     */
    public void addToUndoStack(Long userId, CanvasMessageDto operation) {
        // 清空重做栈（执行新操作后不能再重做）
        getRedoStack(userId).clear();

        Deque<CanvasMessageDto> undoStack = getUndoStack(userId);

        // 尝试合并操作
        if (!tryMergeOperation(undoStack, operation)) {
            // 无法合并则直接添加
            undoStack.push(operation);
        }

        // 限制栈大小，防止内存溢出
        maintainStackSizes(userId);
    }

    /**
     * 尝试将新操作与栈顶操作合并
     *
     * @param undoStack 撤销栈
     * @param operation 新操作
     * @return 是否成功合并
     */
    private boolean tryMergeOperation(Deque<CanvasMessageDto> undoStack, CanvasMessageDto operation) {
        if (undoStack.isEmpty()) {
            return false;
        }

        CanvasMessageDto topOperation = undoStack.peek();

        // 检查是否可以合并
        if (canMergeOperations(topOperation, operation)) {
            // 合并操作
            CanvasMessageDto mergedOperation = mergeOperations(topOperation, operation);
            // 替换栈顶操作
            undoStack.pop();
            undoStack.push(mergedOperation);
            return true;
        }

        return false;
    }

    /**
     * 判断两个操作是否可以合并
     *
     * @param op1 操作1
     * @param op2 操作2
     * @return 是否可以合并
     */
    private boolean canMergeOperations(CanvasMessageDto op1, CanvasMessageDto op2) {
        // 必须是同一项目
        if (!Objects.equals(op1.getProjectId(), op2.getProjectId())) {
            return false;
        }

        // 必须是同一用户
        if (!Objects.equals(op1.getUserId(), op2.getUserId())) {
            return false;
        }

        // 必须是同一类型的操作
        if (op1.getType() != op2.getType()) {
            return false;
        }

        // 必须是元素操作
        if (op1.getType() != CanvasMessageTypeEnum.OPERATION_ELEMENT) {
            return false;
        }

        // 操作数据不能为空
        if (op1.getData() == null || op2.getData() == null) {
            return false;
        }

        // 操作类型必须相同
        if (op1.getData().getAction() != op2.getData().getAction()) {
            return false;
        }

        // 必须是移动或调整大小操作才能合并
        OperactionActionEnum action = op1.getData().getAction();
        if (action != OperactionActionEnum.MOVE_ELEMENT && action != OperactionActionEnum.RESIZE_ELEMENT) {
            return false;
        }

        // 时间窗口检查
        if (Math.abs(op1.getTimestamp() - op2.getTimestamp()) > MERGE_TIME_WINDOW) {
            return false;
        }

        // 获取元素ID进行比较
        String dataId1 = getDataId(op1.getData());
        String dataId2 = getDataId(op2.getData());

        return StringUtils.hasText(dataId1) && dataId1.equals(dataId2);
    }

    /**
     * 从操作数据中提取元素ID
     *
     * @param operation 操作数据
     * @return 元素ID
     */
    private String getDataId(ElementOperationDto operation) {
        try {
            if (operation.getNewData() != null && operation.getNewData().has("dataId")) {
                return operation.getNewData().get("dataId").asText();
            }
        } catch (Exception e) {
            log.warn("Failed to extract element ID from operation: {}", operation, e);
        }
        return null;
    }

    /**
     * 合并两个操作
     *
     * @param op1 操作1
     * @param op2 操作2
     * @return 合并后的操作
     */
    private CanvasMessageDto mergeOperations(CanvasMessageDto op1, CanvasMessageDto op2) {
        // 创建合并后的操作
        CanvasMessageDto mergedOperation = BeanCopierUtils.copyProperties(op2, CanvasMessageDto.class);
        // 使用最新的操作数据作为合并结果
        mergedOperation.setTimestamp(Math.max(op1.getTimestamp(), op2.getTimestamp()));
        // 合并版本号
        if (op1.getVersion() != null && op2.getVersion() != null) {
            mergedOperation.setVersion(Math.max(op1.getVersion(), op2.getVersion()));
        }
        return mergedOperation;
    }

    /**
     * 执行撤销操作
     *
     * @param userId 用户ID
     * @return 需要广播的撤销操作
     */
    public CanvasMessageDto performUndo(Long userId) {
        Deque<CanvasMessageDto> undoStack = getUndoStack(userId);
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
        Deque<CanvasMessageDto> redoStack = getRedoStack(userId);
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
        if (data != null) {
            data.setNewData(data.getOldData());
        }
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
    private Deque<CanvasMessageDto> getUndoStack(Long userId) {
        return userUndoStacks.computeIfAbsent(userId, k -> new ArrayDeque<>());
    }

    /**
     * 获取用户的重做栈
     */
    private Deque<CanvasMessageDto> getRedoStack(Long userId) {
        return userRedoStacks.computeIfAbsent(userId, k -> new ArrayDeque<>());
    }

    /**
     * 维护栈大小，防止内存溢出
     */
    private void maintainStackSizes(Long userId) {
        Deque<CanvasMessageDto> undoStack = getUndoStack(userId);
        Deque<CanvasMessageDto> redoStack = getRedoStack(userId);

        // 限制每个栈最多保存指定数量的操作
        while (undoStack.size() > MAX_STACK_SIZE) {
            // 移除最旧的操作
            undoStack.removeLast();
        }

        while (redoStack.size() > MAX_STACK_SIZE) {
            // 移除最旧的操作
            redoStack.removeLast();
        }
    }

    /**
     * 压缩操作栈
     * 移除连续的可抵消操作，例如：添加元素A然后删除元素A
     *
     * @param userId 用户ID
     */
    public void compressStack(Long userId) {
        Deque<CanvasMessageDto> undoStack = getUndoStack(userId);
        Deque<CanvasMessageDto> compressedStack = new ArrayDeque<>();

        // 压缩撤销栈
        compressOperationStack(undoStack, compressedStack);

        // 替换原栈
        userUndoStacks.put(userId, compressedStack);
    }

    /**
     * 压缩操作栈的具体实现
     *
     * @param originalStack   原始栈
     * @param compressedStack 压缩后的栈
     */
    private void compressOperationStack(Deque<CanvasMessageDto> originalStack, Deque<CanvasMessageDto> compressedStack) {
        for (CanvasMessageDto operation : originalStack) {
            if (compressedStack.isEmpty()) {
                compressedStack.push(operation);
            } else {
                CanvasMessageDto topOperation = compressedStack.peek();
                // 检查是否可以抵消
                if (canCancelOperations(topOperation, operation)) {
                    // 可以抵消，移除栈顶操作
                    compressedStack.pop();
                } else {
                    // 不能抵消，添加到压缩栈
                    compressedStack.push(operation);
                }
            }
        }

        // 反转栈顺序，因为我们需要保持原有的顺序
        ArrayDeque<CanvasMessageDto> tempStack = new ArrayDeque<>();
        while (!compressedStack.isEmpty()) {
            tempStack.push(compressedStack.pop());
        }
        compressedStack.addAll(tempStack);
    }

    /**
     * 判断两个操作是否可以抵消
     *
     * @param op1 操作1
     * @param op2 操作2
     * @return 是否可以抵消
     */
    private boolean canCancelOperations(CanvasMessageDto op1, CanvasMessageDto op2) {
        // 必须是同一项目
        if (!Objects.equals(op1.getProjectId(), op2.getProjectId())) {
            return false;
        }
        // 必须是同一用户
        if (!Objects.equals(op1.getUserId(), op2.getUserId())) {
            return false;
        }
        // 必须是元素操作
        if (op1.getType() != CanvasMessageTypeEnum.OPERATION_ELEMENT
            || op2.getType() != CanvasMessageTypeEnum.OPERATION_ELEMENT) {
            return false;
        }
        // 操作数据不能为空
        if (op1.getData() == null || op2.getData() == null) {
            return false;
        }
        // 必须是添加和删除操作
        OperactionActionEnum action1 = op1.getData().getAction();
        OperactionActionEnum action2 = op2.getData().getAction();
        if ((action1 == OperactionActionEnum.ADD_ELEMENT && action2 == OperactionActionEnum.DELETE_ELEMENT)
            || (action1 == OperactionActionEnum.DELETE_ELEMENT && action2 == OperactionActionEnum.ADD_ELEMENT)) {
            // 获取元素ID进行比较
            String dataId1 = getDataId(op1.getData());
            String dataId2 = getDataId(op2.getData());
            return StringUtils.hasText(dataId1) && dataId1.equals(dataId2);
        }
        return false;
    }

    /**
     * 清空用户的撤销和重做栈
     *
     * @param userId 用户ID
     */
    public void clearUserStacks(Long userId) {
        if (userId != null) {
            userUndoStacks.remove(userId);
            userRedoStacks.remove(userId);
        }
    }
}
