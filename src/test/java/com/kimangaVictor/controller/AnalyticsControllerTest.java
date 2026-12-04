package com.kimangaVictor.controller;

import com.kimangaVictor.config.PortfolioProperties;
import com.kimangaVictor.dto.request.AnalyticsEventRequest;
import com.kimangaVictor.service.AnalyticsService;
import com.kimangaVictor.service.RateLimitService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AnalyticsControllerTest {

    private static final String EVENT = """
            {"type":"page_view","path":"/","referrer":"https://example.com","target":null}
            """;

    @Mock
    private AnalyticsService analyticsService;

    private ValidatorFactory validatorFactory;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        PortfolioProperties properties = new PortfolioProperties(
                new PortfolioProperties.Cors(List.of("https://10krhinooo.github.io")),
                new PortfolioProperties.Contact(5, 4000),
                new PortfolioProperties.Github("10krhinooo", "", List.of()),
                new PortfolioProperties.Admin("test-admin-key"),
                new PortfolioProperties.Analytics("test-salt", 60),
                new PortfolioProperties.Seed(false));
        validatorFactory = Validation.buildDefaultValidatorFactory();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new AnalyticsController(analyticsService, new RateLimitService(properties),
                        JsonMapper.builder().build(), validatorFactory.getValidator()))
                .build();
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void textPlainJson_fromSendBeacon_returns202AndRecords() throws Exception {
        mockMvc.perform(post("/api/analytics/event")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(EVENT))
                .andExpect(status().isAccepted());

        verify(analyticsService).record(
                new AnalyticsEventRequest("page_view", "/", "https://example.com", null), "127.0.0.1");
    }

    @Test
    void applicationJson_returns202AndRecords() throws Exception {
        mockMvc.perform(post("/api/analytics/event")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EVENT))
                .andExpect(status().isAccepted());

        verify(analyticsService).record(any(AnalyticsEventRequest.class), anyString());
    }

    @Test
    void malformedBody_returns202AndRecordsNothing() throws Exception {
        mockMvc.perform(post("/api/analytics/event")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("{not json"))
                .andExpect(status().isAccepted());

        verify(analyticsService, never()).record(any(), anyString());
    }

    @Test
    void invalidEvent_returns202AndRecordsNothing() throws Exception {
        mockMvc.perform(post("/api/analytics/event")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"\"}"))
                .andExpect(status().isAccepted());

        verify(analyticsService, never()).record(any(), anyString());
    }
}
