package aidetectimage.hungtruong.ai.gemini;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.Prompts;
import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.json.JsonMapper;

class GeminiAnalyzerTest {

    private static final String URL = "http://gemini.test/models/gemini-3.5-flash:generateContent";
    private static final byte[] IMAGE = {1, 2, 3};

    private MockRestServiceServer server;
    private GeminiAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://gemini.test");
        server = MockRestServiceServer.bindTo(builder).build();
        analyzer = new GeminiAnalyzer(builder,
                new AppProperties.Gemini("test-key", "gemini-3.5-flash", Duration.ofSeconds(5)),
                new Prompts(Prompts.DEFAULT_VERSION), JsonMapper.builder().build(), Duration.ZERO);
    }

    private static String ok() {
        return GeminiResponseParserTest.wrap(GeminiResponseParserTest.LANDSLIDE_ANSWER);
    }

    @Test
    void sendsImagePromptAndSchema() {
        server.expect(once(), requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.contents[0].parts[0].inlineData.mimeType").value("image/png"))
                .andExpect(jsonPath("$.contents[0].parts[0].inlineData.data").value("AQID"))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value(Matchers.containsString("sạt lở")))
                .andExpect(jsonPath("$.contents[0].parts[1].text").value(Matchers.containsString("thang 0 đến 1000")))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.verdict.enum[0]").value("LANDSLIDE"))
                .andRespond(withSuccess(ok(), MediaType.APPLICATION_JSON));

        AiAnalysis ai = analyzer.analyze(IMAGE, "image/png");

        server.verify();
        assertThat(ai.verdict()).isEqualTo(Verdict.LANDSLIDE);
        assertThat(ai.modelName()).isEqualTo("gemini-3.5-flash/" + Prompts.DEFAULT_VERSION);
    }

    @Test
    void promptWithBox2dAsksForYFirstCoordinates() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://gemini.test");
        MockRestServiceServer v6Server = MockRestServiceServer.bindTo(builder).build();
        GeminiAnalyzer v6 = new GeminiAnalyzer(builder,
                new AppProperties.Gemini("test-key", "gemini-3.5-flash", Duration.ofSeconds(5)),
                new Prompts("landslide-v6"), JsonMapper.builder().build(), Duration.ZERO);
        v6Server.expect(once(), requestTo(URL))
                .andExpect(jsonPath("$.contents[0].parts[1].text").value(Matchers.containsString("[ymin, xmin, ymax, xmax]")))
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.regions.items.properties.box_2d").exists())
                .andExpect(jsonPath("$.generationConfig.responseSchema.properties.regions.items.properties.bbox_2d").doesNotExist())
                .andRespond(withSuccess(ok(), MediaType.APPLICATION_JSON));

        v6.analyze(IMAGE, "image/png");

        v6Server.verify();
    }

    @Test
    void retriesOnceWhenOverloaded() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(once(), requestTo(URL)).andRespond(withSuccess(ok(), MediaType.APPLICATION_JSON));

        assertThat(analyzer.analyze(IMAGE, "image/png").verdict()).isEqualTo(Verdict.LANDSLIDE);
        server.verify();
    }

    @Test
    void givesUpAfterTwoServerErrors() {
        server.expect(twice(), requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_UNAVAILABLE");
        server.verify();
    }

    @Test
    void retriesOnceOnUnreadableAnswer() {
        server.expect(twice(), requestTo(URL))
                .andRespond(withSuccess(GeminiResponseParserTest.wrap("hỏng"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_BAD_RESPONSE");
        server.verify();
    }

    @Test
    void quotaExceededIsNotRetried() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_QUOTA_EXCEEDED");
        server.verify();
    }

    @Test
    void rejectedKeyIsUnavailable() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .extracting("code").isEqualTo("AI_UNAVAILABLE");
        server.verify();
    }

    @Test
    void missingKeyFailsAtStartup() {
        assertThatThrownBy(() -> new GeminiAnalyzer(RestClient.builder(),
                new AppProperties.Gemini(" ", "gemini-3.5-flash", null), new Prompts(Prompts.DEFAULT_VERSION), JsonMapper.builder().build(), Duration.ZERO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("GEMINI_API_KEY");
    }
}
