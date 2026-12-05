package aidetectimage.hungtruong.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import aidetectimage.hungtruong.ai.gemini.GeminiAnalyzer;
import aidetectimage.hungtruong.ai.groq.GroqAnalyzer;
import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.json.JsonMapper;

class FallbackAnalyzerTest {

    private static final byte[] IMAGE = {1, 2, 3};

    private final AiAnalysis backup = new FakeAnalyzer().analyze(IMAGE, "image/png");

    private static VisionAnalyzer failing(String code) {
        return (image, mime) -> {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, code, "lỗi " + code);
        };
    }

    @Test
    void usesPrimaryWhenItAnswers() {
        AtomicInteger fallbackCalls = new AtomicInteger();
        AiAnalysis main = new FakeAnalyzer().analyze(IMAGE, "image/png");
        FallbackAnalyzer analyzer = new FallbackAnalyzer("gemini", (i, m) -> main, "groq", (i, m) -> {
            fallbackCalls.incrementAndGet();
            return backup;
        });

        assertThat(analyzer.analyze(IMAGE, "image/png")).isSameAs(main);
        assertThat(fallbackCalls).hasValue(0);
    }

    @Test
    void switchesToFallbackOnQuotaUnavailableOrBadResponse() {
        for (String code : FallbackAnalyzer.FALLBACK_CODES) {
            FallbackAnalyzer analyzer = new FallbackAnalyzer("gemini", failing(code), "groq", (i, m) -> backup);
            assertThat(analyzer.analyze(IMAGE, "image/png")).isSameAs(backup);
        }
    }

    @Test
    void keepsImageErrorsFromPrimary() {
        for (String code : new String[] {"AI_BLOCKED", "FILE_TOO_LARGE"}) {
            AtomicInteger fallbackCalls = new AtomicInteger();
            FallbackAnalyzer analyzer = new FallbackAnalyzer("gemini", failing(code), "groq", (i, m) -> {
                fallbackCalls.incrementAndGet();
                return backup;
            });
            assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(code));
            assertThat(fallbackCalls).hasValue(0);
        }
    }

    @Test
    void reportsPrimaryErrorWhenFallbackAlsoFails() {
        FallbackAnalyzer analyzer = new FallbackAnalyzer("gemini", failing("AI_QUOTA_EXCEEDED"), "groq",
                failing("AI_UNAVAILABLE"));

        assertThatThrownBy(() -> analyzer.analyze(IMAGE, "image/png"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("AI_QUOTA_EXCEEDED"));
    }

    private static AppProperties props(String provider, String fallback, String groqKey) {
        return new AppProperties(null,
                new AppProperties.Ai(provider, fallback, Prompts.DEFAULT_VERSION,
                        new AppProperties.Gemini("gemini-key", "gemini-3.5-flash", Duration.ofSeconds(5)),
                        new AppProperties.Groq(groqKey, "qwen/qwen3.8-27b", Duration.ofSeconds(5))),
                null, null);
    }

    @Test
    void configWrapsPrimaryWithFallback() {
        VisionAnalyzer analyzer = AiConfig.build(props("gemini", "groq", "groq-key"), new JsonMapper());

        assertThat(analyzer).isInstanceOf(FallbackAnalyzer.class);
    }

    @Test
    void configUsesPrimaryOnlyWithoutUsableFallback() {
        JsonMapper mapper = new JsonMapper();

        assertThat(AiConfig.build(props("gemini", "", "groq-key"), mapper)).isInstanceOf(GeminiAnalyzer.class);
        assertThat(AiConfig.build(props("gemini", "gemini", "groq-key"), mapper)).isInstanceOf(GeminiAnalyzer.class);
        assertThat(AiConfig.build(props("gemini", "groq", ""), mapper)).isInstanceOf(GeminiAnalyzer.class);
        assertThat(AiConfig.build(props("groq", null, "groq-key"), mapper)).isInstanceOf(GroqAnalyzer.class);
    }

    @Test
    void configRejectsUnknownProvider() {
        assertThatThrownBy(() -> AiConfig.build(props("openai", "groq", "groq-key"), new JsonMapper()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AI_PROVIDER");
    }
}
