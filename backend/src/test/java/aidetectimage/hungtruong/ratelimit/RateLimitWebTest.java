package aidetectimage.hungtruong.ratelimit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import aidetectimage.hungtruong.TestImages;
import aidetectimage.hungtruong.ai.FakeAnalyzer;
import aidetectimage.hungtruong.analysis.AnalysisController;
import aidetectimage.hungtruong.analysis.AnalysisRepository;
import aidetectimage.hungtruong.analysis.AnalysisService;
import aidetectimage.hungtruong.analysis.ImageValidator;
import aidetectimage.hungtruong.analysis.entity.Analysis;
import aidetectimage.hungtruong.config.AppConfig;
import aidetectimage.hungtruong.config.SecurityConfig;
import aidetectimage.hungtruong.risk.RiskClassifier;

@WebMvcTest(AnalysisController.class)
@ActiveProfiles("test")
@TestPropertySource(properties = "app.rate-limit.per-minute=2")
@Import({AppConfig.class, SecurityConfig.class, AnalysisService.class, ImageValidator.class, FakeAnalyzer.class, RiskClassifier.class})
class RateLimitWebTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AnalysisRepository repository;

    private static MockMultipartHttpServletRequestBuilder upload(String ip) {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/analyses")
                .file(new MockMultipartFile("file", "a.png", "image/png", TestImages.encode("png")));
        request.with(r -> {
            r.setRemoteAddr(ip);
            return r;
        });
        return request;
    }

    @Test
    void thirdUploadInAMinuteGets429WithRetryAfter() throws Exception {
        when(repository.save(any(Analysis.class))).thenAnswer(inv -> {
            Analysis a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });

        mvc.perform(upload("10.0.0.7")).andExpect(status().isOk());
        mvc.perform(upload("10.0.0.7")).andExpect(status().isOk());
        mvc.perform(upload("10.0.0.7"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Vui lòng thử lại sau")));
        mvc.perform(upload("10.0.0.8")).andExpect(status().isOk());
    }
}
