package com.nailsalon.booking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class TimeConfig {

    // 「今天」與「已過去」要看店家所在地的時間，不能跟著伺服器時區跑
    @Bean
    public Clock shopClock() {
        return Clock.system(ZoneId.of("Asia/Taipei"));
    }
}
