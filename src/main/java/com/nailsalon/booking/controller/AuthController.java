package com.nailsalon.booking.controller;

import com.nailsalon.booking.dto.RegistrationForm;
import com.nailsalon.booking.entity.User;
import com.nailsalon.booking.repository.UserRepository;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.nio.charset.StandardCharsets;

@Controller
public class AuthController {

    // BCrypt 只支援 72 bytes，超過時 encoder 會拋例外；中文一個字佔 3 bytes，所以不能只數字元
    private static final int BCRYPT_MAX_BYTES = 72;

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute RegistrationForm form, BindingResult result) {
        if (result.hasErrors()
                || form.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            return "redirect:/register?invalid";
        }
        if (userRepository.existsByEmailIgnoreCase(form.email())) {
            return "redirect:/register?error";
        }

        User user = new User();
        user.setEmail(form.email());
        user.setPasswordHash(passwordEncoder.encode(form.password()));
        user.setName(form.name());
        user.setPhone(form.phone());
        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            // 兩個請求同時註冊同一個 Email 時都會通過上面的檢查，最後由資料庫唯一約束擋下
            log.warn("註冊失敗：違反資料庫約束（可能是同時註冊同一個 Email）");
            return "redirect:/register?error";
        }

        return "redirect:/login?registered";
    }
}
