package com.cdfeih.ot.java.handler;


import com.cdfeih.ot.java.dto.CanvasMessageDto;
import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.service.IAddElementService;
import com.cdfeih.ot.java.service.IDeleteElementService;
import com.cdfeih.ot.java.service.IMoveElementService;
import com.cdfeih.ot.java.service.IResizeElementService;
import com.cdfeih.ot.java.service.IUpdateElementService;
import com.cdfeih.ot.java.utils.BeanCopierUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:15
 */
@RequiredArgsConstructor
@Component
@Slf4j
public class OperationalTransformationConflictResolver implements ConflictResolver {
    // 存储每个画布的操作历史记录
    private final ConcurrentHashMap<Long, List<CanvasMessageDto>> operationHistory = new ConcurrentHashMap<>();
    // 存储每个画布的当前版本号
    private final ConcurrentHashMap<Long, Long> canvasVersions = new ConcurrentHashMap<>();

    private final IAddElementService addElementService;
    private final IDeleteElementService deleteElementService;
    private final IMoveElementService moveElementService;
    private final IResizeElementService resizeElementService;
    private final IUpdateElementService updateElementService;


    @Override
    public CanvasMessageDto resolveConflicts(CanvasMessageDto messageDto) {
        try {
            ElementOperationDto elementOperation = messageDto.getData();
            long operationVersion = null != messageDto.getVersion() ? messageDto.getVersion() : 0;
            // 获取工程当前版本
            long currentVersion = canvasVersions.getOrDefault(messageDto.getProjectId(), 0L);
            // 如果操作版本较旧，需要进行转换
            if (operationVersion < currentVersion) {
                // 获取并发操作历史
                List<CanvasMessageDto> concurrentOps = getConcurrentOperations(messageDto.getProjectId(), operationVersion);
                // 依次进行操作转换
                ElementOperationDto transformedOperation = elementOperation;
                for (CanvasMessageDto record : concurrentOps) {
                    transformedOperation = transformOperation(transformedOperation, record.getData());
                }
                // 更新操作版本号
                messageDto.setVersion(currentVersion);
                messageDto.setData(transformedOperation);
                return messageDto;
            } else {
                // 版本号一致，无需转换
                ElementOperationDto elementOperationDto = directOperation(elementOperation);
                messageDto.setData(elementOperationDto);
                return messageDto;
            }
        } catch (Exception e) {
            log.error("Error resolving conflicts for operation: {}", messageDto, e);
            return messageDto;
        }
    }

    @Override
    public void registerOperation(CanvasMessageDto messageDto) {
        try {
            // 更新画布版本号
            long newVersion = canvasVersions.compute(messageDto.getProjectId(), (key, oldValue) ->
                (oldValue == null ? 0 : oldValue) + 1);
            CanvasMessageDto recordOp = BeanCopierUtils.copyProperties(messageDto, CanvasMessageDto.class);
            // 创建操作记录
            recordOp.setTimestamp(System.currentTimeMillis());
            recordOp.setVersion(newVersion);
            // 添加到操作历史
            operationHistory.computeIfAbsent(recordOp.getProjectId(), k -> new ArrayList<>()).add(recordOp);

            // 维护历史记录大小，避免内存溢出
            maintainHistorySize(recordOp.getProjectId());
        } catch (Exception e) {
            log.error("Error registering operation: {}", messageDto, e);
        }
    }

    /**
     * 获取并发操作历史
     */
    private List<CanvasMessageDto> getConcurrentOperations(Long targetId, long version) {
        List<CanvasMessageDto> history = operationHistory.getOrDefault(targetId, new ArrayList<>());
        return history.stream()
            .filter(record -> record.getVersion() > version)
            .sorted(Comparator.comparingLong(CanvasMessageDto::getVersion))
            .collect(Collectors.toList());
    }

    /**
     * 操作转换函数 OT(op, otherOp) -> transformedOp
     */
    private ElementOperationDto transformOperation(ElementOperationDto op, ElementOperationDto otherOp) {
        return switch (op.getAction()) {
            case ADD_ELEMENT -> addElementService.resolveConflict(op, otherOp);
            case DELETE_ELEMENT -> deleteElementService.resolveConflict(op, otherOp);
            case MOVE_ELEMENT -> moveElementService.resolveConflict(op, otherOp);
            case RESIZE_ELEMENT -> resizeElementService.resolveConflict(op, otherOp);
            case UPDATE_ELEMENT -> updateElementService.resolveConflict(op, otherOp);
            // 对于未知操作类型，直接返回原操作
            default -> op;
        };
    }

    private ElementOperationDto directOperation(ElementOperationDto op) {
        return switch (op.getAction()) {
            case ADD_ELEMENT -> addElementService.doAction(op);
            case DELETE_ELEMENT -> deleteElementService.doAction(op);
            case MOVE_ELEMENT -> moveElementService.doAction(op);
            case RESIZE_ELEMENT -> resizeElementService.doAction(op);
            case UPDATE_ELEMENT -> updateElementService.doAction(op);
            // 对于未知操作类型，直接返回原操作
            default -> op;
        };
    }

    /**
     * 维护历史记录大小
     */
    private void maintainHistorySize(Long targetId) {
        List<CanvasMessageDto> history = operationHistory.get(targetId);

        if (history != null && history.size() > 1000) {
            // 保留最新的1000条记录
            int size = history.size();
            // 删除最旧的记录，保留最新的
            history.subList(0, size - 1000).clear();
        }
    }

    /**
     * 清空画布数据（最后一个用户断链后才能清空）
     *
     * @param projectId 项目ID
     */
    @Override
    public void clearCanvasMap(Long projectId) {
        if (projectId != null) {
            operationHistory.remove(projectId);
            canvasVersions.remove(projectId);
        }
    }
}
