package com.cdfeih.ot.java.service.impl;


import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.enums.OperactionActionEnum;
import com.cdfeih.ot.java.service.IUpdateElementService;
import org.springframework.stereotype.Service;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 11:31
 */
@Service
public class UpdateElementServiceImpl implements IUpdateElementService {
    @Override
    public ElementOperationDto doAction(ElementOperationDto messageDto) {
        // todo 业务实现
        // 记得填充反向字段
        return null;
    }

    @Override
    public ElementOperationDto resolveConflict(ElementOperationDto currentOp, ElementOperationDto otherOp) {
        Long dataId = currentOp.getNewData().get("dataId").asLong();
        OperactionActionEnum otherAction = otherOp.getAction();

        switch (otherAction) {
            case DELETE_ELEMENT:
                // 如果元素被删除，属性修改操作空操作
                Long otherDataId1 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId1)) {
                    return currentOp;
                }
                break;
            case UPDATE_ELEMENT:
                // 如果两个属性修改操作针对同一元素
                Long otherDataId2 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId2)) {
                    // 返回最新的属性修改操作
                    return otherOp;
                }
                break;
            default:
                // 对于未知操作类型，直接返回原操作
                return currentOp;
        }
        return doAction(currentOp);
    }
}
