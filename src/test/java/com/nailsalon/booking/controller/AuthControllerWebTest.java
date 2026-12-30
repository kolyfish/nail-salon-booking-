package com.nailsalon.booking.controller;

import com.nailsalon.booking.config.SecurityConfig;
import com.nailsalon.booking.entity.User;
import com.nailsalon.booking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 不需要資料庫：只載入 Web 層，Repository 用假的
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    private ResultActions register(String email, String password, String name) throws Exception {
        return mockMvc.perform(post("/register")
                .param("email", email)
                .param("password", password)
                .param("name", name)
                .with(csrf()));
    }

    @Test
    void validRegistrationIsSaved() throws Exception {
        register("new@example.com", "Passw0rd!", "新客人").andExpect(redirectedUrl("/login?registered"));
        verify(userRepository).save(any(User.class));
    }

    @ParameterizedTest
    @CsvSource({
            "'', Passw0rd!, 客人",
            "not-an-email, Passw0rd!, 客人",
            "a@example.com, '', 客人",
            "a@example.com, '   ', 客人",
            "a@example.com, Passw0rd!, ''"
    })
    void invalidInputIsRejectedBeforeSaving(String email, String password, String name) throws Exception {
        register(email, password, name).andExpect(redirectedUrl("/register?invalid"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void missingFieldsAreRejected() throws Exception {
        mockMvc.perform(post("/register").with(csrf())).andExpect(redirectedUrl("/register?invalid"));
    }

    @Test
    void passwordLongerThanBcryptLimitIsRejected() throws Exception {
        // 25 個中文字 = 75 bytes，字元數沒超過 72 但 bytes 超過
        register("a@example.com", "密".repeat(25), "客人").andExpect(redirectedUrl("/register?invalid"));
        register("a@example.com", "密".repeat(24), "客人").andExpect(redirectedUrl("/login?registered"));
    }

    @Test
    void concurrentDuplicateEmailShowsErrorInsteadOf500() throws Exception {
        when(userRepository.save(any())).thenThrow(new DataIntegrityViolationException("uq_app_user_email"));
        register("same@example.com", "Passw0rd!", "客人").andExpect(redirectedUrl("/register?error"));
    }

    @ParameterizedTest
    @CsvSource({"/login", "/login?registered", "/register", "/register?invalid"})
    void publicPagesRenderWithoutLogin(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(status().isOk());
    }

    // 寫在 HTML 裡的外部樣式沒回應時會拖住 load，預約頁的時段就不會出現
    @Test
    void externalFontsAreNotLoadedFromMarkup() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(content().string(containsString("https://fonts.googleapis.com/css2")))
                .andExpect(content().string(not(containsString("href=\"https://fonts.googleapis.com/css2"))));
    }

    // 這裡只載入 AuthController，所以登入後是 404，代表已放行而不是被導回登入頁
    @ParameterizedTest
    @CsvSource({"/book/1", "/my-bookings"})
    void pagesRedirectToLogin(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get(url).with(user("member"))).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({"/api/appointments", "/api/availability"})
    void apiReturns401InsteadOfLoginPage(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(url).with(csrf())).andExpect(status().isUnauthorized());
        mockMvc.perform(post(url)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(url).with(user("member"))).andExpect(status().isNotFound());
    }
}
