package com.cdfeih.ot.java.service.impl;


import com.cdfeih.ot.java.dto.ElementOperationDto;
import com.cdfeih.ot.java.service.IAddElementService;
import org.springframework.stereotype.Service;

/**
 * 添加元素操作服务实现类
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 11:31
 */
@Service
public class AddElementServiceImpl implements IAddElementService {
    @Override
    public ElementOperationDto doAction(ElementOperationDto messageDto) {
        // 业务实现
        // 针对添加操作，记得填充dataId字段，
        // 必须填充反向操作， add -> delete
        
        // 示例实现：实际业务中需要根据具体需求实现
        ElementOperationDto result = new ElementOperationDto();
        result.setAction(messageDto.getAction());
        result.setNewData(messageDto.getNewData());
        result.setOldData(messageDto.getOldData());
        // 在实际业务中，这里应该生成dataId并设置到newData中
        return result;
    }

    @Override
    public ElementOperationDto resolveConflict(ElementOperationDto currentOp, ElementOperationDto otherOp) {
        // 添加操作通常不受其他操作影响，一般直接执行
        return doAction(currentOp);
    }
}
