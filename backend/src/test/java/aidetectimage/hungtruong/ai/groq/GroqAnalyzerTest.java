package aidetectimage.hungtruong.ai.groq;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.time.Duration;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import aidetectimage.hungtruong.TestImages;
import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.Prompts;
import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.json.JsonMapper;

class GroqAnalyzerTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final String URL = "http://groq.test/chat/completions";
    private static final byte[] IMAGE = {1, 2, 3};
    private static final String MODEL = "qwen/qwen3.8-27b";

    private static final String ANSWER = """
            {"imageNotes":"Ảnh chụp mặt đất.","verdict":"LANDSLIDE","probability":0.9,
             "regions":[{"label":"Khối trượt","points":[{"x":100,"y":100},{"x":400,"y":100},{"x":400,"y":500}],
                         "confidence":0.8,"reason":"Đất trơ."}],
             "evidence":[{"sign":"Vách trượt","detail":"Ở đỉnh sườn.","regionIndex":0}],
             "explanation":"Có sạt lở."}
            """;

    private MockRestServiceServer server;
    private GroqAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://groq.test");
        server = MockRestServiceServer.bindTo(builder).build();
        analyzer = new GroqAnalyzer(builder, new AppProperties.Groq("gsk_test", MODEL, Duration.ofSeconds(5)),
                new Prompts(Prompts.DEFAULT_VERSION), MAPPER, Duration.ZERO);
    }

    static String reply(String content, String finishReason) {
        return MAPPER.createObjectNode().set("choices", MAPPER.createArrayNode().add(MAPPER.createObjectNode()
                .put("finish_reason", finishReason)
                .set("message", MAPPER.createObjectNode().put("role", "assistant").put("content", content))))
                .toString();
    }

    @Test
    void sendsImageAsDataUrlWithJsonMode() {
        server.expect(once(), requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer gsk_test"))
                .andExpect(jsonPath("$.model").value(MODEL))
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[0].content").value(Matchers.containsString("Định dạng trả về")))
                .andExpect(jsonPath("$.messages[1].content[1].image_url.url").value("data:image/png;base64,AQID"))
                .andRespond(withSuccess(reply(ANSWER, "stop"), MediaType.APPLICATION_JSON));

        AiAnalysis ai = analyzer.analyze(IMAGE, "image/png");

        server.verify();
        assertThat(ai.verdict()).isEqualTo(Verdict.LANDSLIDE);
        assertThat(ai.regions().get(0).polygon()[1][0]).isEqualTo(0.4);
        assertThat(ai.evidence().get(0).regionIndex()).isZero();
        assertThat(ai.provider()).isEqualTo("groq");
        assertThat(ai.modelName()).isEqualTo(MODEL + "/" + Prompts.DEFAULT_VERSION);
        assertThat(ai.rawResponse()).contains("\"choices\"");
    }

    @Test
    void pixelCoordinatesAreScaledByImageSize() {
        byte[] png = TestImages.encode("png");
        server.expect(once(), requestTo(URL))
                .andExpect(jsonPath("$.messages[1].content[0].text").value(Matchers.containsString("Ảnh rộng 64 px, cao 48 px")))
                .andRespond(withSuccess(reply("""
                        {"verdict":"LANDSLIDE","probability":0.9,"regions":[{"label":"a",
                         "points":[{"x":0,"y":0},{"x":32,"y":0},{"x":32,"y":24},{"x":64,"y":48}],"confidence":0.9,"reason":"r"}],
                         "evidence":[],"explanation":"e","imageNotes":"n"}
                        """, "stop"), MediaType.APPLICATION_JSON));

        AiAnalysis ai = analyzer.analyze(png, "image/png");

        assertThat(ai.regions().get(0).polygon()[2]).containsExactly(0.5, 0.5);
        assertThat(ai.regions().get(0).polygon()[3]).containsExactly(1.0, 1.0);
    }

    @Test
    void unreadableSizeFallsBackToNormalizedScale() {
        server.expect(once(), requestTo(URL))
                .andExpect(jsonPath("$.messages[1].content[0].text").value(Matchers.containsString("thang 0 đến 1000")))
                .andRespond(withSuccess(reply(ANSWER, "stop"), MediaType.APPLICATION_JSON));

        assertThat(analyzer.analyze(IMAGE, "image/webp").regions().get(0).polygon()[1][0]).isEqualTo(0.4);
    }

    @Test
    void readsBoxAndArrayPolygonInPixels() {
        byte[] png = TestImages.encode("png");
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(reply("""
                {"verdict":"LANDSLIDE","probability":0.9,"regions":[{"label":"a","bbox_2d":[16,12,48,36],
                 "polygon":[[16,12],[48,12],[48,36],[16,36]],"confidence":0.9,"reason":"r"}],
                 "evidence":[],"explanation":"e","imageNotes":"n"}
                """, "stop"), MediaType.APPLICATION_JSON));

        AiAnalysis.AiRegion region = analyzer.analyze(png, "image/png").regions().get(0);

        assertThat(region.box()).containsExactly(0.25, 0.25, 0.75, 0.75);
        assertThat(region.polygon()[2]).containsExactly(0.75, 0.75);
    }

    @Test
    void unknownPromptVersionFailsAtStartup() {
        assertThatThrownBy(() -> new Prompts("landslide-khong-co"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AI_PROMPT_VERSION");
    }

    @Test
    void retriesWhenJsonModeFails() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"code\":\"json_validate_failed\"}}"));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(reply(ANSWER, "stop"), MediaType.APPLICATION_JSON));

        assertThat(analyzer.analyze(IMAGE, "image/png").verdict()).isEqualTo(Verdict.LANDSLIDE);
        server.verify();
    }

    @Test
    void truncatedAnswerIsBadResponse() {
        server.expect(twice(), requestTo(URL))
                .andRespond(withSuccess(reply("{\"verdict\":\"LANDSL", "length"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_BAD_RESPONSE");
        server.verify();
    }

    @Test
    void contentFilterIsBlocked() {
        server.expect(once(), requestTo(URL))
                .andRespond(withSuccess(reply(null, "content_filter"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_BLOCKED");
    }

    @Test
    void shortRateLimitWaitIsRetried() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"message\":\"Rate limit reached. Please try again in 20ms.\"}}"));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(reply(ANSWER, "stop"), MediaType.APPLICATION_JSON));

        assertThat(analyzer.analyze(IMAGE, "image/png").verdict()).isEqualTo(Verdict.LANDSLIDE);
        server.verify();
    }

    @Test
    void longRateLimitWaitIsQuotaExceeded() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .header("retry-after", "60"));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_QUOTA_EXCEEDED");
        server.verify();
    }

    @Test
    void connectionResetIsRetried() {
        server.expect(once(), requestTo(URL)).andRespond(withException(new IOException("Connection reset")));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(reply(ANSWER, "stop"), MediaType.APPLICATION_JSON));

        assertThat(analyzer.analyze(IMAGE, "image/png").verdict()).isEqualTo(Verdict.LANDSLIDE);
        server.verify();
    }

    @Test
    void rateLimitIsQuotaExceeded() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_QUOTA_EXCEEDED");
    }

    @Test
    void invalidKeyIsUnavailable() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_UNAVAILABLE");
    }

    @Test
    void missingKeyFailsAtStartup() {
        assertThatThrownBy(() -> new GroqAnalyzer(RestClient.builder(), new AppProperties.Groq("", MODEL, null),
                new Prompts(Prompts.DEFAULT_VERSION), MAPPER, Duration.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("GROQ_API_KEY");
    }
}
