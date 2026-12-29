package com.nailsalon.booking;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.entity.BlockedDate;
import com.nailsalon.booking.entity.Service;
import com.nailsalon.booking.entity.User;
import com.nailsalon.booking.repository.AppointmentRepository;
import com.nailsalon.booking.repository.BlockedDateRepository;
import com.nailsalon.booking.repository.ServiceRepository;
import com.nailsalon.booking.repository.UserRepository;
import com.nailsalon.booking.service.AppUserPrincipal;
import com.nailsalon.booking.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 用 local 設定加 H2 記憶體資料庫跑完整流程，不需要 SQL Server
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:flow;LOCK_TIMEOUT=10000")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class BookingFlowTest {

    /** 2030-01-05 是週六，營業 10:00–20:00 */
    private static final String DAY = "2030-01-05";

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

    @Test
    void visitorSeesOnlyActiveServices() throws Exception {
        deep.setActive(false);
        serviceRepository.save(deep);
        mockMvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("美甲預約</a>")));
        mockMvc.perform(get("/services")).andExpect(status().isOk())
                .andExpect(content().string(containsString(basic.getName())))
                .andExpect(content().string(containsString("NT$ 800")))
                .andExpect(content().string(not(containsString(deep.getName()))));
        mockMvc.perform(get("/book/{id}", deep.getId()).with(user(amy))).andExpect(status().isNotFound());
        book(amy, deep, DAY + "T10:00").andExpect(status().isNotFound());
    }

    @Test
    void anonymousPagesRedirectButApiReturns401() throws Exception {
        mockMvc.perform(get("/my-bookings")).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/book/1")).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/api/availability")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/appointments").with(csrf())).andExpect(status().isUnauthorized());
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
    void pastAppointmentCannotBeCancelled() throws Exception {
        Appointment past = new Appointment();
        past.setUser(userRepository.findById(amy.getId()).orElseThrow());
        past.setService(basic);
        past.setStartAt(LocalDateTime.of(2020, 1, 4, 10, 0));
        past.setEndAt(LocalDateTime.of(2020, 1, 4, 11, 0));
        appointmentRepository.save(past);
        cancel(amy, past).andExpect(status().isConflict());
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

    @Test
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
