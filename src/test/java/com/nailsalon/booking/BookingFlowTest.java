package com.nailsalon.booking;

import com.nailsalon.booking.entity.User;
import com.nailsalon.booking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;

// 用 local 設定加 H2 記憶體資料庫，不需要 SQL Server
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:flow;LOCK_TIMEOUT=2000")
@ActiveProfiles("local")
class BookingFlowTest extends BookingFlowScenarios {

    // 只在 H2 測：SQL Server 預設不分大小寫，唯一約束會擋下這種資料
    @Test
    void accountsDifferingOnlyByCaseCanBothLogIn(@Autowired MockMvc mockMvc, @Autowired UserRepository users,
                                                 @Autowired PasswordEncoder encoder) throws Exception {
        for (String email : List.of("Old@example.com", "old@example.com")) {
            User user = new User();
            user.setEmail(email);
            user.setName(email);
            user.setPasswordHash(encoder.encode("pw-" + email));
            users.save(user);
        }
        for (String email : List.of("Old@example.com", "old@example.com")) {
            mockMvc.perform(formLogin("/login").user(email).password("pw-" + email))
                    .andExpect(authenticated().withUsername(email));
        }
    }
}
