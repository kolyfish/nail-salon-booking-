package com.nailsalon.booking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 長度上限對齊 V1__create_tables.sql 的欄位，避免超長輸入到資料庫才失敗變成 500
public record RegistrationForm(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank String password,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 50) String phone) {
}
