package com.help.dto.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateSlotsRequest {

    @NotNull(message = "可用时间列表不能为空")
    @Size(max = 20, message = "可用时间段最多20个")
    @Valid
    private List<AvailableSlotRequest> slots;
}
