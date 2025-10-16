package com.cdfeih.ot.java.service.impl;

import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.service.IDeleteElementService;
import org.springframework.stereotype.Service;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 11:31
 */
@Service
public class DeleteElementServiceImpl implements IDeleteElementService {
    @Override
    public ElementOperationDto doAction(ElementOperationDto messageDto) {
        // todo 业务实现
        // 填充反向操作， delete -> add
        return null;
    }

    @Override
    public ElementOperationDto resolveConflict(ElementOperationDto currentOp, ElementOperationDto otherOp) {
        Long dataId = currentOp.getNewData().get("dataId").asLong();
        switch (otherOp.getAction()) {
            case DELETE_ELEMENT:
                // 如果两个删除操作针对同一元素（别人已经删除了）
                Long otherDataId1 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId1)) {
                    // 空操作，忽略当前操作 不在去删除数据库的数据因为别人已经删除了
                    return currentOp;
                }
                break;
            case MOVE_ELEMENT:
            case RESIZE_ELEMENT:
            case UPDATE_ELEMENT:
                // 如果其他操作针对同一元素，删除操作需要更新元素引用
                Long otherDataId2 = otherOp.getNewData().get("dataId").asLong();
                if (dataId.equals(otherDataId2)) {
                    // 元素被其他操作修改后删除，直接返回删除操作
                    return doAction(currentOp);
                }
                break;
            default:
                // 对于未知操作类型，直接返回原操作
                return currentOp;
        }
        return doAction(currentOp);
    }
}
