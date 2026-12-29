package com.nailsalon.booking.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var loginPage = new LoginUrlAuthenticationEntryPoint("/login");
        var forbidden = new AccessDeniedHandlerImpl();
        http
                .authorizeHttpRequests(auth -> auth
                        // 決策: 只列公開頁面，其他一律要登入；忘記設定時是打不開，而不是外洩
                        // 注意: formLogin 只放行 /login 與 ?error、?logout，少了 /login 這項，註冊後的 /login?registered 會被擋
                        .requestMatchers("/", "/services", "/login", "/register", "/error",
                                "/app.css", "/app.js", "/crystal.js", "/images/**").permitAll()
                        .anyRequest().authenticated())
                // 決策: API 回 401 而不是導向登入頁，否則前端 fetch 會拿到登入頁的 HTML 並誤判成功
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> {
                            if (isApi(request)) {
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                            } else {
                                loginPage.commence(request, response, e);
                            }
                        })
                        // 原因: CSRF 檢查早於登入檢查，未登入的 POST 會先在這裡被擋，不處理就會回 403
                        .accessDeniedHandler((request, response, e) -> {
                            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                                forbidden.handle(request, response, e);
                            } else if (isApi(request)) {
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                            } else {
                                // 登入或註冊頁放太久才送出：重新整理就能繼續，不該顯示 403
                                response.sendRedirect(request.getContextPath() + "/login?expired");
                            }
                        }))
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }

    private static boolean isApi(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }
}
