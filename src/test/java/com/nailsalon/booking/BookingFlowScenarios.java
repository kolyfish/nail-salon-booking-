package com.nailsalon.booking;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.entity.BlockedDate;
import com.nailsalon.booking.entity.Service;
import com.nailsalon.booking.entity.User;
import com.nailsalon.booking.repository.AppointmentRepository;
import com.nailsalon.booking.repository.BlockedDateRepository;
import com.nailsalon.booking.repository.BusinessHoursRepository;
import com.nailsalon.booking.repository.ServiceRepository;
import com.nailsalon.booking.repository.UserRepository;
import com.nailsalon.booking.service.AppUserPrincipal;
import com.nailsalon.booking.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 完整流程的測試情境，H2 與 SQL Server 各跑一次；鎖定行為兩邊不同，不能只測一邊 */
@SpringBootTest
@AutoConfigureMockMvc
// 內部設定類別不會自動套用到子類別，要明確匯入
@Import(BookingFlowScenarios.FixedClock.class)
abstract class BookingFlowScenarios {

    /** 2030-01-05 是週六，營業 10:00–20:00 */
    private static final String DAY = "2030-01-05";

    // 只能預約 90 天內，所以固定「現在」是 2030-01-04（週五）12:00，測試才不會隨時間失敗
    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2030-01-04T04:00:00Z"), ZoneId.of("Asia/Taipei"));
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ServiceRepository serviceRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private BlockedDateRepository blockedDateRepository;
    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private BusinessHoursRepository businessHoursRepository;
    @Autowired
    private TransactionTemplate transaction;

    private AppUserPrincipal amy;
    private AppUserPrincipal bob;
    private Service basic;
    private Service deep;

    @BeforeEach
    void reset() {
        appointmentRepository.deleteAll();
        blockedDateRepository.deleteAll();
        userRepository.deleteAll();
        amy = member("amy@example.com");
        bob = member("bob@example.com");
        List<Service> services = serviceRepository.findAll();
        services.forEach(s -> s.setActive(true));
        serviceRepository.saveAll(services);
        basic = services.get(0);
        deep = services.get(1);
    }

    private AppUserPrincipal member(String email) {
        User user = new User();
        user.setEmail(email);
        user.setName(email);
        user.setPasswordHash("hash");
        return new AppUserPrincipal(userRepository.save(user));
    }

    private ResultActions book(AppUserPrincipal who, Service service, String startAt) throws Exception {
        return mockMvc.perform(post("/api/appointments").with(user(who)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceId\":%d,\"startAt\":\"%s\"}".formatted(service.getId(), startAt)));
    }

    private ResultActions slots(Service service, String date) throws Exception {
        return mockMvc.perform(get("/api/availability").with(user(amy))
                .param("serviceId", service.getId().toString()).param("date", date));
    }

    private ResultActions cancel(AppUserPrincipal who, Appointment appointment) throws Exception {
        return mockMvc.perform(post("/api/appointments/{id}/cancel", appointment.getId()).with(user(who)).with(csrf()));
    }

    private Appointment saveForAmy(LocalDateTime startAt, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setUser(userRepository.findById(amy.getId()).orElseThrow());
        appointment.setService(basic);
        appointment.setStartAt(startAt);
        appointment.setEndAt(startAt.plusHours(1));
        appointment.setStatus(status);
        return appointmentRepository.save(appointment);
    }

    @Test
    void visitorCanRegisterThenLogIn() throws Exception {
        var form = post("/register").with(csrf())
                .param("email", "new@example.com").param("password", "Passw0rd!").param("name", "新客人");
        mockMvc.perform(form).andExpect(redirectedUrl("/login?registered"));
        mockMvc.perform(form).andExpect(redirectedUrl("/register?error"));
        assertEquals(3, userRepository.count());

        mockMvc.perform(formLogin().user("new@example.com").password("Passw0rd!")).andExpect(authenticated());
        // Email 不分大小寫：能登入，也不能再註冊一次
        mockMvc.perform(formLogin().user("New@Example.com").password("Passw0rd!")).andExpect(authenticated());
        mockMvc.perform(post("/register").with(csrf()).param("email", "NEW@example.com")
                .param("password", "Passw0rd!").param("name", "新客人")).andExpect(redirectedUrl("/register?error"));
        assertEquals(3, userRepository.count());
        // 密碼錯誤與帳號不存在要有相同結果，不能透露帳號是否存在
        mockMvc.perform(formLogin().user("new@example.com").password("wrong"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mockMvc.perform(formLogin().user("nobody@example.com").password("wrong"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void expiredFormGoesBackToLoginWithExplanation() throws Exception {
        mockMvc.perform(post("/login")).andExpect(redirectedUrl("/login?expired"));
        mockMvc.perform(get("/login?expired")).andExpect(content().string(containsString("頁面放太久")));
        mockMvc.perform(post("/logout").with(user(amy))).andExpect(status().isForbidden());
    }

    @Test
    void visitorSeesOnlyActiveServices() throws Exception {
        deep.setActive(false);
        serviceRepository.save(deep);
        mockMvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("美甲預約</a>")));
        // 靜態檔漏放行時，訪客看不到圖，登入後還會被導到那個檔案
        for (String file : List.of("/app.css", "/app.js", "/crystal.js", "/images/manicure.jpg")) {
            mockMvc.perform(get(file)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/services")).andExpect(status().isOk())
                .andExpect(content().string(containsString(basic.getName())))
                .andExpect(content().string(containsString("NT$ 800")))
                .andExpect(content().string(not(containsString(deep.getName()))));
        mockMvc.perform(get("/book/{id}", deep.getId()).with(user(amy))).andExpect(status().isNotFound());
        mockMvc.perform(get("/book/abc").with(user(amy))).andExpect(status().isNotFound());
        book(amy, deep, DAY + "T10:00").andExpect(status().isNotFound());
    }

    @Test
    void anonymousPagesRedirectButApiReturns401() throws Exception {
        mockMvc.perform(get("/my-bookings")).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/book/1")).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/api/availability")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/appointments").with(csrf())).andExpect(status().isUnauthorized());
        // 登入逾時的瀏覽器送出的 token 已失效，CSRF 檢查會先擋下
        mockMvc.perform(post("/api/appointments")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/appointments/1/cancel")).andExpect(status().isUnauthorized());
        // 已登入但沒有 token 仍是 403，確認 CSRF 保護還在
        mockMvc.perform(post("/api/appointments").with(user(amy))).andExpect(status().isForbidden());
    }

    @Test
    void bookedSlotDisappearsForEveryServiceAndReopensAfterCancel() throws Exception {
        book(amy, basic, DAY + "T13:00").andExpect(status().isCreated());
        slots(deep, DAY).andExpect(jsonPath("$.slots", not(hasItem("12:00"))))
                .andExpect(jsonPath("$.slots", hasItem("14:00")));
        book(bob, deep, DAY + "T12:00").andExpect(status().isConflict());

        Appointment appointment = appointmentRepository.findAll().get(0);
        cancel(bob, appointment).andExpect(status().isForbidden());
        cancel(amy, appointment).andExpect(status().isNoContent());
        assertEquals(AppointmentStatus.CANCELLED,
                appointmentRepository.findById(appointment.getId()).orElseThrow().getStatus());
        slots(deep, DAY).andExpect(jsonPath("$.slots", hasItem("12:00")));
    }

    @Test
    void unavailableTimesAreRejected() throws Exception {
        book(amy, basic, DAY + "T19:30").andExpect(status().isConflict()); // 做不完就打烊
        book(amy, basic, DAY + "T10:10").andExpect(status().isConflict()); // 不在 30 分鐘間隔上
        book(amy, basic, "2030-01-07T10:00").andExpect(status().isConflict()); // 週一公休
        book(amy, basic, "2020-01-04T10:00").andExpect(status().isConflict()); // 已過去
        BlockedDate blocked = new BlockedDate();
        blocked.setDate(java.time.LocalDate.parse(DAY));
        blockedDateRepository.save(blocked);
        slots(basic, DAY).andExpect(jsonPath("$.slots").isEmpty());
        book(amy, basic, DAY + "T10:00").andExpect(status().isConflict());
        assertEquals(0, appointmentRepository.count());
    }

    @Test
    void sundayUsesItsOwnBusinessHours() throws Exception {
        // 週日 10:00–18:00，60 分鐘的服務最晚 17:00 開始
        slots(basic, "2030-01-06").andExpect(jsonPath("$.slots[0]").value("10:00"))
                .andExpect(jsonPath("$.slots[-1]").value("17:00"));
    }

    @Test
    void onlyDatesFromTodayThrough90DaysAreBookable() throws Exception {
        slots(basic, "2030-01-04").andExpect(jsonPath("$.slots[0]").value("12:30"));
        slots(basic, "2030-01-03").andExpect(jsonPath("$.slots").isEmpty());
        slots(basic, "2030-04-04").andExpect(jsonPath("$.slots", hasItem("10:00"))); // 第 90 天，週四
        slots(basic, "2030-04-05").andExpect(jsonPath("$.slots").isEmpty());
        slots(basic, "-999999999-01-01").andExpect(status().isOk()).andExpect(jsonPath("$.slots").isEmpty());
        slots(basic, "+999999999-12-31").andExpect(status().isOk()).andExpect(jsonPath("$.slots").isEmpty());
        book(amy, basic, "2030-04-05T10:00").andExpect(status().isConflict());
        book(amy, basic, "+999999999-12-31T10:00").andExpect(status().isConflict());
        mockMvc.perform(get("/book/{id}", basic.getId()).with(user(amy)))
                .andExpect(content().string(stringContainsInOrder("min=\"2030-01-04\"", "max=\"2030-04-04\"")));
    }

    @Test
    void eachMemberKeepsAtMostThreeUpcomingBookings() throws Exception {
        saveForAmy(LocalDateTime.of(2029, 12, 1, 10, 0), AppointmentStatus.CONFIRMED); // 過去的不算
        saveForAmy(LocalDateTime.of(2030, 1, 8, 10, 0), AppointmentStatus.CANCELLED); // 已取消的不算
        for (String time : List.of("T10:00", "T11:00", "T12:00")) {
            book(amy, basic, DAY + time).andExpect(status().isCreated());
        }
        book(amy, basic, DAY + "T15:00").andExpect(status().isUnprocessableContent());
        book(bob, basic, DAY + "T15:00").andExpect(status().isCreated());
    }

    @Test
    void lockHeldTooLongReturns503AndRecovers() throws Exception {
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (var pool = new AutoCloseablePool(1)) {
            Future<Boolean> holder = pool.submit(() -> transaction.execute(tx -> {
                businessHoursRepository.findByWeekdayForUpdate(6);
                held.countDown();
                try {
                    return release.await(30, java.util.concurrent.TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            }));
            held.await();
            book(amy, basic, DAY + "T10:00").andExpect(status().isServiceUnavailable());
            release.countDown();
            holder.get();
        }
        book(amy, basic, DAY + "T10:00").andExpect(status().isCreated());
    }

    @Test
    void startTimeWithTimeZoneIsRejected() throws Exception {
        book(amy, basic, DAY + "T10:00:00Z").andExpect(status().isBadRequest());
        book(amy, basic, DAY + "T10:00:00+08:00").andExpect(status().isBadRequest());
        assertEquals(0, appointmentRepository.count());
    }

    @Test
    void pastAppointmentCannotBeCancelled() throws Exception {
        Appointment past = saveForAmy(LocalDateTime.of(2020, 1, 4, 10, 0), AppointmentStatus.CONFIRMED);
        cancel(amy, past).andExpect(status().isConflict());
    }

    @Test
    void bookingsListUpcomingFirstThenHistoryNewestFirst() throws Exception {
        saveForAmy(LocalDateTime.of(2030, 1, 12, 10, 0), AppointmentStatus.CONFIRMED);
        saveForAmy(LocalDateTime.of(2030, 1, 8, 10, 0), AppointmentStatus.CONFIRMED);
        saveForAmy(LocalDateTime.of(2030, 1, 10, 10, 0), AppointmentStatus.CANCELLED);
        saveForAmy(LocalDateTime.of(2029, 12, 1, 10, 0), AppointmentStatus.CONFIRMED);
        saveForAmy(LocalDateTime.of(2029, 12, 8, 10, 0), AppointmentStatus.CONFIRMED);
        mockMvc.perform(get("/my-bookings").with(user(amy)))
                .andExpect(model().attribute("upcoming", hasSize(2)))
                .andExpect(content().string(stringContainsInOrder("1 月 8 日", "1 月 12 日", "過去與已取消",
                        "2030 年 1 月 10 日", "已取消", "2029 年 12 月 8 日", "2029 年 12 月 1 日", "已結束")));
    }

    @Test
    void memberSeesOnlyOwnBookings() throws Exception {
        book(amy, basic, DAY + "T13:00").andExpect(status().isCreated());
        mockMvc.perform(get("/my-bookings").with(user(amy))).andExpect(status().isOk())
                .andExpect(content().string(containsString("1 月 5 日 13:00")));
        mockMvc.perform(get("/my-bookings").with(user(bob))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("1 月 5 日 13:00"))));
        mockMvc.perform(get("/book/{id}", basic.getId()).with(user(amy))).andExpect(status().isOk())
                .andExpect(content().string(containsString("請於現場付款")));
    }

    @RepeatedTest(5)
    void concurrentRequestsForOverlappingSlotsCreateExactlyOneBooking() throws Exception {
        int requests = 8;
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = new AutoCloseablePool(requests)) {
            List<Future<Boolean>> results = java.util.stream.IntStream.range(0, requests)
                    .mapToObj(i -> pool.submit(() -> {
                        start.await();
                        try {
                            // 輪流用不同服務與不同開始時間，但時段都互相重疊
                            appointmentService.create(amy.getId(), (i % 2 == 0 ? basic : deep).getId(),
                                    LocalDateTime.parse(DAY + (i % 2 == 0 ? "T13:00" : "T12:30")));
                            return true;
                        } catch (ResponseStatusException e) {
                            assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
                            return false;
                        }
                    })).toList();
            start.countDown();
            int created = 0;
            for (Future<Boolean> result : results) {
                created += result.get() ? 1 : 0;
            }
            assertEquals(1, created);
        }
        assertEquals(1, appointmentRepository.count());
    }

    // ExecutorService 到 Java 19 才能用 try-with-resources，專案是 Java 17
    private record AutoCloseablePool(java.util.concurrent.ExecutorService pool) implements AutoCloseable {
        AutoCloseablePool(int threads) {
            this(Executors.newFixedThreadPool(threads));
        }

        <T> Future<T> submit(Callable<T> task) {
            return pool.submit(task);
        }

        @Override
        public void close() {
            pool.shutdownNow();
        }
    }
}
