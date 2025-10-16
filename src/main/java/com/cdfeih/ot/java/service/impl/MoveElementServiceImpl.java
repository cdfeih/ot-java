package com.cdfeih.ot.java.service.impl;

import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.enums.OperactionActionEnum;
import com.cdfeih.ot.java.service.IMoveElementService;
import org.springframework.stereotype.Service;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 11:31
 */
@Service
public class MoveElementServiceImpl implements IMoveElementService {
    @Override
    public ElementOperationDto doAction(ElementOperationDto messageDto) {
        // todo 业务实现
        // 填充反向操作 move -> move
        return null;
    }

    @Override
    public ElementOperationDto resolveConflict(ElementOperationDto currentOp, ElementOperationDto otherOp) {
        Long dataId = currentOp.getNewData().get("dataId").asLong();
        OperactionActionEnum otherAction = otherOp.getAction();

        switch (otherAction) {
            case DELETE_ELEMENT:
                // 如果元素被删除，移动操作变为NOP
                Long otherDataId1 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId1)) {
                    return currentOp;
                }
                break;
            case MOVE_ELEMENT:
                // 如果两个移动操作针对同一元素
                Long otherDataId2 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId2)) {
                    // 合并移动操作
                    return mergeMoveOperations(currentOp, otherOp);
                }
                break;
            case UPDATE_ELEMENT:
                // 移动和属性修改操作不冲突，都执行
                return doAction(currentOp);
            default:
                // 对于未知操作类型，直接返回原操作
                return currentOp;
        }
        return doAction(currentOp);
    }

    private ElementOperationDto mergeMoveOperations(ElementOperationDto moveOp, ElementOperationDto otherOp) {
        // 合并移动操作逻辑
        ElementOperationDto moveResult = new ElementOperationDto();
        // todo 合并逻辑

        return doAction(moveResult);
    }
}
