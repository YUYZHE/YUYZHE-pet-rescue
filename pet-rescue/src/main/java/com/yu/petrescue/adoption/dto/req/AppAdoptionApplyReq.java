package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Mobile adoption application request.
 */
@Data
public class AppAdoptionApplyReq {

    @NotNull(message = "animalId cannot be null")
    @Positive(message = "animalId must be greater than 0")
    private Long animalId;

    @Size(max = 300, message = "applyNote cannot exceed 300 characters")
    private String applyNote;
}
