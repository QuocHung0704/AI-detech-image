package aidetectimage.hungtruong.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AnalysisServiceTest {

    @Test
    void answerFromPrimaryAiIsNotBackup() {
        assertThat(AnalysisService.answeredByBackup("gemini", "gemini")).isFalse();
        assertThat(AnalysisService.answeredByBackup(" Gemini ", "gemini")).isFalse();
        assertThat(AnalysisService.answeredByBackup("fake", "fake")).isFalse();
    }

    @Test
    void answerFromFallbackAiIsBackup() {
        assertThat(AnalysisService.answeredByBackup("gemini", "groq")).isTrue();
    }

    @Test
    void unknownProviderIsNotBackup() {
        assertThat(AnalysisService.answeredByBackup(null, "groq")).isFalse();
        assertThat(AnalysisService.answeredByBackup("gemini", null)).isFalse();
    }
}
