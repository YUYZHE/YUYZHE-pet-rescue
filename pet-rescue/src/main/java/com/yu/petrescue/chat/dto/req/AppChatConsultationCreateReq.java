package com.yu.petrescue.chat.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * App端创建或复用宠物咨询会话请求。
 */
@Data
public class AppChatConsultationCreateReq {

    /**
     * 咨询目标宠物ID。
     */
    @NotNull(message = "animalId不能为空")
    @Positive(message = "animalId必须大于0")
    private Long animalId;
}
