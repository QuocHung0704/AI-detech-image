package aidetectimage.hungtruong.ai.gemini;

import java.util.Set;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AnswerParser;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class GeminiResponseParser {

    static final String PROVIDER = "gemini";

    private static final Set<String> BLOCKED_FINISH_REASONS = Set.of(
            "SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST", "SPII", "IMAGE_SAFETY", "IMAGE_PROHIBITED_CONTENT", "RECITATION");

    private final AnswerParser answers;

    public GeminiResponseParser(ObjectMapper mapper) {
        this.answers = new AnswerParser(mapper);
    }

    public AiAnalysis parse(String body, String modelName) {
        JsonNode root = answers.read(body);
        if (!root.path("promptFeedback").path("blockReason").isMissingNode()) {
            throw AnswerParser.blocked();
        }
        JsonNode candidate = root.path("candidates").path(0);
        if (candidate.isMissingNode()) {
            throw AnswerParser.badResponse();
        }
        String finishReason = AnswerParser.text(candidate.path("finishReason"));
        if (finishReason != null && BLOCKED_FINISH_REASONS.contains(finishReason)) {
            throw AnswerParser.blocked();
        }
        return answers.parse(answerText(candidate), PROVIDER, modelName, body);
    }

    private static String answerText(JsonNode candidate) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (part.path("thought").asBoolean(false)) {
                continue;
            }
            String t = AnswerParser.text(part.path("text"));
            if (t != null) {
                sb.append(t);
            }
        }
        return sb.toString();
    }
}
