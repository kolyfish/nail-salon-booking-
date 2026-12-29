package com.nailsalon.booking.controller;

import com.nailsalon.booking.entity.User;
import com.nailsalon.booking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void registrationWithUniqueEmailCreatesUser() throws Exception {
        long before = userRepository.count();

        mockMvc.perform(post("/register")
                        .param("email", "new-customer@example.com")
                        .param("password", "Passw0rd!")
                        .param("name", "新客人")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        assertEquals(before + 1, userRepository.count());
        User saved = userRepository.findByEmailIgnoreCase("new-customer@example.com").orElseThrow();
        assertNotEquals("Passw0rd!", saved.getPasswordHash());
    }

    @Test
    void duplicateEmailRejectedWithoutCreatingSecondUser() throws Exception {
        long before = userRepository.count();

        mockMvc.perform(post("/register")
                        .param("email", "member@example.com")
                        .param("password", "whatever123")
                        .param("name", "重複註冊")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register?error"));

        assertEquals(before, userRepository.count());
    }
}
