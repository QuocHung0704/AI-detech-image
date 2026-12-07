package aidetectimage.hungtruong.analysis;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import aidetectimage.hungtruong.analysis.entity.Analysis;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import aidetectimage.hungtruong.TestImages;
import aidetectimage.hungtruong.ai.FakeAnalyzer;
import aidetectimage.hungtruong.config.AppConfig;
import aidetectimage.hungtruong.config.SecurityConfig;
import aidetectimage.hungtruong.risk.RiskClassifier;

@WebMvcTest(AnalysisController.class)
@ActiveProfiles("test")
@Import({AppConfig.class, SecurityConfig.class, AnalysisService.class, ImageValidator.class, FakeAnalyzer.class, RiskClassifier.class})
class AnalysisControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AnalysisRepository repository;

    @BeforeEach
    void stubRepository() {
        when(repository.save(any(Analysis.class))).thenAnswer(inv -> {
            Analysis a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });
    }

    private static MockMultipartFile file(String name, String contentType, byte[] bytes) {
        return new MockMultipartFile("file", name, contentType, bytes);
    }

    @Test
    void jpegReturnsFullAnalysisResult() throws Exception {
        mvc.perform(multipart("/api/analyses").file(file("mud-creek.jpg", "image/jpeg", TestImages.encode("jpg"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.imageUrl", startsWith("data:image/jpeg;base64,")))
                .andExpect(jsonPath("$.fileName").value("mud-creek.jpg"))
                .andExpect(jsonPath("$.riskLevel").value("CRITICAL"))
                .andExpect(jsonPath("$.confidence", closeTo(0.961, 1e-6)))
                .andExpect(jsonPath("$.affectedAreaPercent", closeTo(34.5, 0.1)))
                .andExpect(jsonPath("$.regions", hasSize(1)))
                .andExpect(jsonPath("$.regions[0].id").value(1))
                .andExpect(jsonPath("$.regions[0].polygon[0][0]").value(0.3))
                .andExpect(jsonPath("$.regions[0].reason").isString())
                .andExpect(jsonPath("$.conclusion").isString())
                .andExpect(jsonPath("$.recommendations", hasSize(4)))
                .andExpect(jsonPath("$.processingMs").isNumber())
                .andExpect(jsonPath("$.processedAt", startsWith("20")))
                .andExpect(jsonPath("$.verdict").value("LANDSLIDE"))
                .andExpect(jsonPath("$.probability").value(0.93))
                .andExpect(jsonPath("$.explanation").isString())
                .andExpect(jsonPath("$.riskProbability").value(0.95))
                .andExpect(jsonPath("$.regions[0].kind").value("LANDSLIDE"))
                .andExpect(jsonPath("$.evidence", hasSize(4)))
                .andExpect(jsonPath("$.evidence[0].regionId").value(1))
                .andExpect(jsonPath("$.evidence[0].effect").value("RAISES"))
                .andExpect(jsonPath("$.evidence[3].effect").value("LOWERS"))
                .andExpect(jsonPath("$.imageNotes").isString())
                .andExpect(jsonPath("$.backupAi").value(false));
    }

    @Test
    void pngIsAccepted() throws Exception {
        mvc.perform(multipart("/api/analyses").file(file("a.png", "image/png", TestImages.encode("png"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl", startsWith("data:image/png;base64,")));
    }

    @Test
    void gifIsRejectedWith415() throws Exception {
        mvc.perform(multipart("/api/analyses").file(file("a.gif", "image/gif", TestImages.encode("gif"))))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"))
                .andExpect(jsonPath("$.message").value("Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP."));
    }

    @Test
    void mimeIsCheckedByContentNotByName() throws Exception {
        mvc.perform(multipart("/api/analyses").file(file("gia-mao.jpg", "image/jpeg", "khong phai anh".getBytes())))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void fileOver10MbIsRejectedWith413() throws Exception {
        byte[] big = Arrays.copyOf(TestImages.encode("jpg"), 10 * 1024 * 1024 + 1);
        mvc.perform(multipart("/api/analyses").file(file("big.jpg", "image/jpeg", big)))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }

    @Test
    void emptyFileIsRejectedWith400() throws Exception {
        mvc.perform(multipart("/api/analyses").file(file("rong.jpg", "image/jpeg", new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_EMPTY"));
    }

    @Test
    void missingFilePartIsRejectedWith400() throws Exception {
        mvc.perform(multipart("/api/analyses").file(new MockMultipartFile("anh", "a.jpg", "image/jpeg", new byte[] {1})))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REQUIRED"));
    }

    @Test
    void nonMultipartRequestIsRejectedWith415() throws Exception {
        mvc.perform(post("/api/analyses").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("MULTIPART_REQUIRED"));
    }

    @Test
    void corsAllowsFrontendOrigin() throws Exception {
        mvc.perform(options("/api/analyses")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
    }

    @Test
    void corsRejectsOtherOrigins() throws Exception {
        mvc.perform(options("/api/analyses")
                        .header(HttpHeaders.ORIGIN, "http://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }
}
