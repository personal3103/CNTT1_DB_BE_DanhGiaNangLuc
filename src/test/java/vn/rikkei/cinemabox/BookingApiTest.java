package vn.rikkei.cinemabox;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.rikkei.cinemabox.booking.BookingService;
import vn.rikkei.cinemabox.booking.CreateBookingRequest;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private Showtime showtimeWithAtLeast(int seats) {
        return showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() >= seats)
                .filter(s -> s.getPrice() * (long) seats <= 1_000_000L)
                .findFirst()
                .orElseThrow();
    }

    private Showtime showtimeWithLessThan(int seats) {
        return showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() < seats)
                .findFirst()
                .orElseThrow();
    }

    private Showtime showtimeWithHighPrice() {
        return showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() >= 6)
                .filter(s -> s.getPrice() * 6L > 1_000_000L)
                .findFirst()
                .orElseThrow();
    }

    private Customer anyCustomer() {
        return customerRepository.findAll().stream().findFirst().orElseThrow();
    }

    private Customer goldCustomer() {
        return customerRepository.findAll().stream()
                .filter(c -> "GOLD".equalsIgnoreCase(c.getMemberLevel()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void datVeHopLe_traVe201VaTruGhe() throws Exception {
        Showtime st = showtimeWithAtLeast(2);
        Customer c = anyCustomer();
        int before = st.getAvailableSeats();
        long expectedTotal = st.getPrice() * 2L;
        if ("GOLD".equalsIgnoreCase(c.getMemberLevel())) {
            expectedTotal = expectedTotal * 80L / 100L;
        }

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + c.getId() + ",\"showtimeId\":" + st.getId() + ",\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(c.getId().intValue()))
                .andExpect(jsonPath("$.showtimeId").value(st.getId().intValue()))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(expectedTotal))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentRef").exists());

        org.junit.jupiter.api.Assertions.assertEquals(before - 2,
                showtimeRepository.findById(st.getId()).orElseThrow().getAvailableSeats());
    }

    @Test
    void khachGoldGiam20PhanTram() throws Exception {
        Showtime st = showtimeWithAtLeast(1);
        Customer c = goldCustomer();
        long expectedTotal = st.getPrice() * 80L / 100L;

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + c.getId() + ",\"showtimeId\":" + st.getId() + ",\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(expectedTotal));
    }

    @Test
    void duLieuSai_traVe400() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":1,\"showtimeId\":1,\"quantity\":7}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showtimeId\":1,\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    void khachHoacSuatChieuKhongTonTai_traVe404() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":999999,\"showtimeId\":1,\"quantity\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":1,\"showtimeId\":999999,\"quantity\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void khongDuGhe_traVe409() throws Exception {
        Showtime st = showtimeWithLessThan(6);
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":1,\"showtimeId\":" + st.getId() + ",\"quantity\":6}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("NOT_ENOUGH_SEATS"));
    }

    @Test
    void thanhToanBiTuChoi_traVe402VaHoanTac() throws Exception {
        Showtime st = showtimeWithHighPrice();
        int before = st.getAvailableSeats();
        Customer c = anyCustomer();

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + c.getId() + ",\"showtimeId\":" + st.getId() + ",\"quantity\":6}"))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        int after = showtimeRepository.findById(st.getId()).orElseThrow().getAvailableSeats();
        org.junit.jupiter.api.Assertions.assertEquals(before, after);
    }

    @Test
    void huyVe_traVeGhe() throws Exception {
        Showtime st = showtimeWithAtLeast(1);
        Customer c = anyCustomer();
        int before = st.getAvailableSeats();

        MvcResult created = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + c.getId() + ",\"showtimeId\":" + st.getId() + ",\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(created.getResponse().getContentAsString());
        long id = node.get("id").asLong();

        mvc.perform(post("/api/bookings/" + id + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        org.junit.jupiter.api.Assertions.assertEquals(before,
                showtimeRepository.findById(st.getId()).orElseThrow().getAvailableSeats());
    }

    @Test
    void nhieuLuongCungDat_traVeDungSoGhe() throws Exception {
        Showtime st = showtimeWithAtLeast(2);
        int before = st.getAvailableSeats();
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger(0);
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    bookingService.create(new CreateBookingRequest(anyCustomer().getId(), st.getId(), 1));
                    success.incrementAndGet();
                } catch (Exception ignored) {
                }
            });
        }
        start.countDown();
        pool.shutdown();
        while (!pool.isTerminated()) {
            Thread.sleep(50);
        }
        org.junit.jupiter.api.Assertions.assertEquals(threads, success.get());
        org.junit.jupiter.api.Assertions.assertEquals(before - threads,
                showtimeRepository.findById(st.getId()).orElseThrow().getAvailableSeats());
    }
}
