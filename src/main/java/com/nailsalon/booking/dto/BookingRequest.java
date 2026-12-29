package com.nailsalon.booking.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

// startAt 是店家當地時間。預設的寬鬆解析會直接丟掉結尾的 Z，把 UTC 時間當成當地時間而差 8 小時
public record BookingRequest(@NotNull Long serviceId,
                             @NotNull @JsonFormat(lenient = OptBoolean.FALSE) LocalDateTime startAt) {
}
