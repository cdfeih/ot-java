package com.cdfeih.ot.java.service.impl;


import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.enums.OperactionActionEnum;
import com.cdfeih.ot.java.service.IResizeElementService;
import org.springframework.stereotype.Service;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 11:31
 */
@Service
public class ResizeElementServiceImpl implements IResizeElementService {
    @Override
    public ElementOperationDto doAction(ElementOperationDto messageDto) {
        // todo 业务实现
        // 记得填充反向字段
        return null;
    }

    @Override
    public ElementOperationDto resolveConflict(ElementOperationDto currentOp, ElementOperationDto otherOp) {
        Long dataId = currentOp.getNewData().get("elementId").asLong();
        OperactionActionEnum otherAction = otherOp.getAction();
        switch (otherAction) {
            case DELETE_ELEMENT:
                // 如果元素被删除，调整大小操作变为NOP
                Long otherDataId1 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId1)) {
                    // todo 创建NOP操作
                    return currentOp;
                }
                break;
            case RESIZE_ELEMENT:
                Long otherDataId2 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId2)) {
                    // 返回最新的调整大小操作
                    return otherOp;
                }
                break;
            case UPDATE_ELEMENT:
            case MOVE_ELEMENT:
            case ADD_ELEMENT:
                // todo 处理其他操作
                break;
            default:
                // 对于未知操作类型，直接返回原操作
                return currentOp;
        }
        return doAction(currentOp);
    }
}
