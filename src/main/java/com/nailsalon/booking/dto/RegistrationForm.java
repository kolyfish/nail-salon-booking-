package com.nailsalon.booking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

// 長度上限對齊 V1__create_tables.sql 的欄位，避免超長輸入到資料庫才失敗變成 500
public record RegistrationForm(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank String password,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 50) String phone) {

    // 手機鍵盤常把第一個字母變大寫；統一存小寫，同一個 Email 才不會變成兩個帳號
    public RegistrationForm {
        email = email == null ? null : email.toLowerCase(Locale.ROOT);
    }
}
