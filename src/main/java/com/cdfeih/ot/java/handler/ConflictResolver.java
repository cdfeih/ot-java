package com.cdfeih.ot.java.handler;


import com.cdfeih.ot.java.dto.CanvasMessageDto;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:16
 */
public interface ConflictResolver {

    CanvasMessageDto resolveConflicts(CanvasMessageDto messageDto);

    void registerOperation(CanvasMessageDto operation);

    void clearCanvasMap(Long projectId);
}
