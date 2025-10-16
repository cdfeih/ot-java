package com.cdfeih.ot.java.service;


import com.cdfeih.ot.java.dto.ElementOperationDto;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/14 11:05
 */
public interface IAddElementService {
    /**
     * 没有冲突，执行执行对应元素的操作
     * 出参中需要填充dataId等字段
     *
     * @param messageDto 操作内容
     * @return 操作结果
     */
    ElementOperationDto doAction(ElementOperationDto messageDto);

    /**
     * 存在冲突，需要合并操作
     *
     * @param currentOp 本次执行操作
     * @param otherOp   存在冲突的操作
     * @return 操作结果
     */
    ElementOperationDto resolveConflict(ElementOperationDto currentOp, ElementOperationDto otherOp);
}
