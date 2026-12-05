package aidetectimage.hungtruong.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import aidetectimage.hungtruong.risk.RiskLevel;
import tools.jackson.databind.json.JsonMapper;

class AnswerParserTest {

    private final AnswerParser parser = new AnswerParser(new JsonMapper());

    @Test
    void readsRiskPredictionRegionKindsAndEvidenceEffects() {
        String answer = """
                {"imageNotes":"Ảnh flycam.","verdict":"NO_LANDSLIDE","probability":0.1,
                 "regions":[{"label":"Đoạn taluy nứt","kind":"RISK","bbox_2d":[100,200,500,600],
                   "polygon":[[100,200],[500,200],[500,600],[100,600]],"confidence":0.7,"reason":"Có vết nứt."}],
                 "evidence":[{"sign":"Vết nứt đỉnh taluy","detail":"Nứt dài.","effect":"RAISES","regionIndex":0},
                   {"sign":"Cây phủ chân dốc","detail":"Cây dày.","effect":"lowers","regionIndex":null}],
                 "riskLevel":"HIGH","riskProbability":0.72,"explanation":"Giải thích."}
                """;

        AiAnalysis ai = parser.parse(answer, "gemini", "m", answer);

        assertThat(ai.verdict()).isEqualTo(Verdict.NO_LANDSLIDE);
        assertThat(ai.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(ai.riskProbability()).isEqualTo(0.72);
        assertThat(ai.regions()).singleElement().satisfies(r -> {
            assertThat(r.kind()).isEqualTo(RegionKind.RISK);
            assertThat(r.box()).containsExactly(0.1, 0.2, 0.5, 0.6);
        });
        assertThat(ai.evidence()).extracting(AiAnalysis.AiEvidence::effect)
                .containsExactly(Effect.RAISES, Effect.LOWERS);
    }

    @Test
    void olderAnswersWithoutPredictionStillParse() {
        String answer = """
                {"verdict":"LANDSLIDE","probability":0.9,
                 "regions":[{"label":"x","polygon":[[0,0],[500,0],[500,500]],"confidence":0.9,"reason":"r"}],
                 "evidence":[{"sign":"s","detail":"d","regionIndex":0}],"explanation":"e","imageNotes":"n"}
                """;

        AiAnalysis ai = parser.parse(answer, "groq", "m", answer);

        assertThat(ai.riskLevel()).isNull();
        assertThat(ai.riskProbability()).isNaN();
        assertThat(ai.regions().getFirst().kind()).isEqualTo(RegionKind.LANDSLIDE);
        assertThat(ai.evidence().getFirst().effect()).isNull();
    }

    @Test
    void unknownEnumValuesBecomeNull() {
        String answer = """
                {"verdict":"LANDSLIDE","probability":0.9,"riskLevel":"EXTREME","regions":[{"kind":"OTHER","polygon":[]}],
                 "evidence":[{"sign":"s","effect":"BOTH"}]}
                """;

        AiAnalysis ai = parser.parse(answer, "gemini", "m", answer);

        assertThat(ai.riskLevel()).isNull();
        assertThat(ai.regions().getFirst().kind()).isEqualTo(RegionKind.LANDSLIDE);
        assertThat(ai.evidence().getFirst().effect()).isNull();
    }
}
