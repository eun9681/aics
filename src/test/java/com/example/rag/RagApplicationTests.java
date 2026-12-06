package com.example.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import javax.imageio.ImageIO;
import com.jayway.jsonpath.JsonPath;
import com.example.rag.dto.GeneratedAnswer;
import com.example.rag.model.Source;
import com.example.rag.repository.RoomApplicationMapper;
import com.example.rag.service.AnswerService;
import com.example.rag.service.NoticeLoader;
import com.example.rag.service.NoticeSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

@Import(RagApplicationTests.AnswerFixture.class)
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:aics;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class RagApplicationTests {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RoomApplicationMapper roomApplications;

    @Autowired
    private NoticeLoader noticeLoader;

    @TestConfiguration(proxyBeanMethods = false)
    static class AnswerFixture {
        @Bean
        @Primary
        AnswerService answerService(ChatClient.Builder builder, NoticeSearchService search) {
            return new AnswerService(builder, search, "") {
                @Override
                public GeneratedAnswer answer(String content) {
                    if ("실패 경로 검증".equals(content)) {
                        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "답변 생성 실패");
                    }
                    return new GeneratedAnswer("신청서를 작성해 주세요.",
                            List.of(new Source("사용 신청 방법", "notice-1", "신청 화면에서 작성합니다.", 0.9)));
                }
            };
        }
    }

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void applicationIsSavedAndReturnsAReceipt() throws Exception {
        mvc.perform(post("/api/room-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application("10:00", "11:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.checkoutCode").doesNotExist());
        assertTrue(jdbc.queryForObject("""
                SELECT COUNT(*) FROM aics_room_applications application
                JOIN aics_application_checkout checkout ON checkout.application_id = application.id
                WHERE application.purpose = ? AND application.applicant_name = ? AND checkout.student_number = ?
                """, Integer.class, "융합 수업 준비", "테스트 신청자", "10525") > 0);
    }

    @Test
    void invalidApplicationTimeIsRejectedBeforeSaving() throws Exception {
        int before = applicationCount();
        mvc.perform(post("/api/room-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application("11:00", "10:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("종료 시간은 시작 시간보다 늦어야 합니다."));
        assertEquals(before, applicationCount());
    }

    @Test
    void invalidStudentNumberIsRejected() throws Exception {
        int before = applicationCount();
        mvc.perform(post("/api/room-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application("10:00", "11:00").replace("10525", "AB123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("학번은 숫자 5자리로 입력해 주세요."));
        assertEquals(before, applicationCount());
    }

    @Test
    void checkoutFindsStudentApplicationAndStoresPhotoOnce() throws Exception {
        String body = mvc.perform(post("/api/room-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application("10:30", "11:30")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.id");
        // 신청 당시 코드가 있던 기존 신청도 학번으로 찾을 수 있어야 한다.
        jdbc.update("UPDATE aics_application_checkout SET checkout_code_hash = ? WHERE application_id = ?",
                "a".repeat(64), id);
        var search = "/api/room-applications/checkout/search";
        var student = "{\"studentNumber\":\"10525\"}";
        mvc.perform(post(search).contentType(MediaType.APPLICATION_JSON).content(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")].startTime").value("10:30:00"))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].applicantName").isEmpty());
        mvc.perform(post(search).contentType(MediaType.APPLICATION_JSON).content("{\"studentNumber\":\"99999\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());


        var image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        var photo = new MockMultipartFile("photo", "room.png", "image/png", output.toByteArray());
        var fakePhoto = new MockMultipartFile("photo", "room.png", "image/png", new byte[] {1, 2, 3});
        var route = "/api/room-applications/{id}/checkout-photo";

        mvc.perform(multipart(route, id).file(photo).param("studentNumber", "99999"))
                .andExpect(status().isNotFound());
        mvc.perform(multipart(route, id).file(fakePhoto).param("studentNumber", "10525"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart(route, id).file(photo).param("studentNumber", "10525"))
                .andExpect(status().isNoContent());
        mvc.perform(multipart(route, id).file(photo).param("studentNumber", "10525"))
                .andExpect(status().isConflict());
        mvc.perform(post(search).contentType(MediaType.APPLICATION_JSON).content(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());

        assertEquals("image/png", jdbc.queryForObject(
                "SELECT photo_type FROM aics_application_checkout WHERE application_id = ?", String.class, id));
        byte[] stored = jdbc.queryForObject(
                "SELECT checkout_photo FROM aics_application_checkout WHERE application_id = ?", byte[].class, id);
        assertTrue(stored.length > 0);
    }

    @Test
    void usageShowsSelectedDateAndPhotoStatus() throws Exception {
        var date = LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(3);
        var request = """
                {"applicantName":"현황 확인","studentNumber":"10526","visitDate":"%s","startTime":"16:00",
                 "endTime":"18:00","purpose":"사용 현황 검증"}
                """.formatted(date);
        Number first = JsonPath.read(mvc.perform(post("/api/room-applications")
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/room-applications")
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated());
        jdbc.update("UPDATE aics_application_checkout SET checked_out_at = CURRENT_TIMESTAMP WHERE application_id = ?",
                first);
        mvc.perform(get("/api/room-applications/status").param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(date.toString()))
                .andExpect(jsonPath("$.currentCount").isNumber())
                .andExpect(jsonPath("$.applications.length()").value(2))
                .andExpect(jsonPath("$.applications[0].startTime").value("16:00:00"))
                .andExpect(jsonPath("$.applications[0].photoUploaded").value(true))
                .andExpect(jsonPath("$.applications[1].photoUploaded").value(false));
        mvc.perform(get("/api/room-applications/status").param("date", date.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applications").isEmpty());

        assertEquals(1, roomApplications.countCurrentApplications(date, LocalTime.of(17, 0)));
        assertEquals(0, roomApplications.countCurrentApplications(date, LocalTime.of(18, 0)));
    }

    @Test
    void inquirySavesTheAnswerAndSources() throws Exception {
        var question = "사용 신청은 어떻게 하나요?";

        mvc.perform(post("/api/inquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"사용 신청은 어떻게 하나요?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.answer").value("신청서를 작성해 주세요."))
                .andExpect(jsonPath("$.sources[0].chunkId").value("notice-1"));

        assertEquals("notice-1", jdbc.queryForObject("""
                SELECT source.chunk_id FROM aics_inquiry_sources source
                JOIN aics_inquiries inquiry ON inquiry.id = source.inquiry_id
                WHERE inquiry.content = ?
                """, String.class, question));
    }

    @Test
    void inquiryIsNotSavedWhenOllamaIsUnavailable() throws Exception {
        var question = "실패 경로 검증";

        mvc.perform(post("/api/inquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"실패 경로 검증\"}"))
                .andExpect(status().isServiceUnavailable());
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM aics_inquiries WHERE content = ?", Integer.class, question));
    }

    @Test
    void publishedGuideCanBeIndexed() throws Exception {
        assertTrue(noticeLoader.load().stream()
                .anyMatch(chunk -> "사용 신청 방법".equals(chunk.getMetadata().get("title"))));
    }

    private int applicationCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM aics_room_applications", Integer.class);
    }

    private String application(String start, String end) {
        return """
                {"applicantName":"테스트 신청자","studentNumber":"10525","visitDate":"%s","startTime":"%s",
                 "endTime":"%s","purpose":"융합 수업 준비"}
                """.formatted(LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(1), start, end);
    }
}
