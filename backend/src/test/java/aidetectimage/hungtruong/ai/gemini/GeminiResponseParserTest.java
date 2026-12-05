package aidetectimage.hungtruong.ai.gemini;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.common.ApiException;
import tools.jackson.databind.json.JsonMapper;

class GeminiResponseParserTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final GeminiResponseParser parser = new GeminiResponseParser(MAPPER);

    static final String LANDSLIDE_ANSWER = """
            {"imageNotes":"Ảnh flycam, rõ nét.","verdict":"LANDSLIDE","probability":0.91,
             "regions":[{"label":"Khối trượt chính","points":[{"x":100,"y":200},{"x":500,"y":200},{"x":500,"y":600},{"x":100,"y":600}],
                         "confidence":0.88,"reason":"Đất trơ có ranh giới sắc nét."}],
             "evidence":[{"sign":"Vách đầu trượt","detail":"Vòng cung ở đỉnh sườn.","regionIndex":0},
                         {"sign":"Mưa nhiều","detail":"Mặt đất ẩm.","regionIndex":null}],
             "explanation":"Có khối trượt lớn."}
            """;

    static String wrap(String answer) {
        return MAPPER.createObjectNode()
                .set("candidates", MAPPER.createArrayNode().add(MAPPER.createObjectNode()
                        .put("finishReason", "STOP")
                        .set("content", MAPPER.createObjectNode().set("parts", MAPPER.createArrayNode()
                                .add(MAPPER.createObjectNode().put("text", "suy nghĩ").put("thought", true))
                                .add(MAPPER.createObjectNode().put("text", answer))))))
                .toString();
    }

    @Test
    void mapsAnswerToAnalysis() {
        String body = wrap(LANDSLIDE_ANSWER);

        AiAnalysis ai = parser.parse(body, "gemini-3.5-flash/landslide-v1");

        assertThat(ai.verdict()).isEqualTo(Verdict.LANDSLIDE);
        assertThat(ai.probability()).isEqualTo(0.91);
        assertThat(ai.regions()).hasSize(1);
        assertThat(ai.regions().get(0).polygon()).hasNumberOfRows(4);
        assertThat(ai.regions().get(0).polygon()[2][0]).isCloseTo(0.5, within(1e-9));
        assertThat(ai.regions().get(0).polygon()[2][1]).isCloseTo(0.6, within(1e-9));
        assertThat(ai.regions().get(0).reason()).isEqualTo("Đất trơ có ranh giới sắc nét.");
        assertThat(ai.evidence()).extracting(AiAnalysis.AiEvidence::regionIndex).containsExactly(0, null);
        assertThat(ai.explanation()).isEqualTo("Có khối trượt lớn.");
        assertThat(ai.imageNotes()).isEqualTo("Ảnh flycam, rõ nét.");
        assertThat(ai.provider()).isEqualTo("gemini");
        assertThat(ai.modelName()).isEqualTo("gemini-3.5-flash/landslide-v1");
        assertThat(ai.rawResponse()).isEqualTo(body);
    }

    @Test
    void acceptsAnswerWrappedInCodeFence() {
        AiAnalysis ai = parser.parse(wrap("```json\n" + LANDSLIDE_ANSWER + "\n```"), "m");

        assertThat(ai.verdict()).isEqualTo(Verdict.LANDSLIDE);
    }

    @Test
    void unknownVerdictAndMissingNumbersAreLeftForClassifier() {
        AiAnalysis ai = parser.parse(wrap("""
                {"verdict":"MAYBE","regions":[{"label":"x","points":[{"x":1,"y":2}]}],"evidence":[]}
                """), "m");

        assertThat(ai.verdict()).isNull();
        assertThat(ai.probability()).isNaN();
        assertThat(ai.regions().get(0).confidence()).isNaN();
        assertThat(ai.explanation()).isNull();
    }

    @Test
    void invalidJsonIsBadResponse() {
        assertThatThrownBy(() -> parser.parse(wrap("không phải JSON"), "m"))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("AI_BAD_RESPONSE");
        assertThatThrownBy(() -> parser.parse("{\"candidates\":[]}", "m"))
                .extracting("code").isEqualTo("AI_BAD_RESPONSE");
        assertThatThrownBy(() -> parser.parse(wrap("{\"probability\":0.5}"), "m"))
                .extracting("code").isEqualTo("AI_BAD_RESPONSE");
    }

    @Test
    void safetyBlockIsReported() {
        assertThatThrownBy(() -> parser.parse("{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}", "m"))
                .extracting("code").isEqualTo("AI_BLOCKED");
        assertThatThrownBy(() -> parser.parse("{\"candidates\":[{\"finishReason\":\"IMAGE_SAFETY\"}]}", "m"))
                .extracting("code").isEqualTo("AI_BLOCKED");
    }
}
