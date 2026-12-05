package aidetectimage.hungtruong.ai.gemini;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.common.ApiException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class GeminiResponseParser {

    static final String PROVIDER = "gemini";

    private static final double COORDINATE_SCALE = 1000.0;

    private static final Set<String> BLOCKED_FINISH_REASONS = Set.of(
            "SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST", "SPII", "IMAGE_SAFETY", "IMAGE_PROHIBITED_CONTENT", "RECITATION");

    private final ObjectMapper mapper;

    public GeminiResponseParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public AiAnalysis parse(String body, String modelName) {
        JsonNode root = read(body);
        if (!root.path("promptFeedback").path("blockReason").isMissingNode()) {
            throw blocked();
        }
        JsonNode candidate = root.path("candidates").path(0);
        if (candidate.isMissingNode()) {
            throw badResponse();
        }
        String finishReason = text(candidate.path("finishReason"));
        if (finishReason != null && BLOCKED_FINISH_REASONS.contains(finishReason)) {
            throw blocked();
        }

        JsonNode result = read(stripFence(answerText(candidate)));
        if (!result.isObject() || !result.has("verdict")) {
            throw badResponse();
        }

        return new AiAnalysis(
                verdict(result.path("verdict")),
                number(result.path("probability")),
                regions(result.path("regions")),
                evidence(result.path("evidence")),
                text(result.path("explanation")),
                text(result.path("imageNotes")),
                PROVIDER,
                modelName,
                body);
    }

    private JsonNode read(String json) {
        if (json == null || json.isBlank()) {
            throw badResponse();
        }
        try {
            return mapper.readTree(json);
        } catch (JacksonException e) {
            throw badResponse();
        }
    }

    private static String answerText(JsonNode candidate) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (part.path("thought").asBoolean(false)) {
                continue;
            }
            String t = text(part.path("text"));
            if (t != null) {
                sb.append(t);
            }
        }
        return sb.toString().trim();
    }

    private static String stripFence(String s) {
        if (!s.startsWith("```")) {
            return s;
        }
        int firstLineEnd = s.indexOf('\n');
        int lastFence = s.lastIndexOf("```");
        if (firstLineEnd < 0 || lastFence <= firstLineEnd) {
            return s;
        }
        return s.substring(firstLineEnd + 1, lastFence).trim();
    }

    private static Verdict verdict(JsonNode node) {
        String v = text(node);
        if (v == null) {
            return null;
        }
        try {
            return Verdict.valueOf(v.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static List<AiRegion> regions(JsonNode node) {
        List<AiRegion> out = new ArrayList<>();
        for (JsonNode r : node) {
            List<double[]> points = new ArrayList<>();
            for (JsonNode p : r.path("points")) {
                double x = number(p.path("x"));
                double y = number(p.path("y"));
                if (Double.isFinite(x) && Double.isFinite(y)) {
                    points.add(new double[] {x / COORDINATE_SCALE, y / COORDINATE_SCALE});
                }
            }
            out.add(new AiRegion(
                    text(r.path("label")),
                    points.toArray(double[][]::new),
                    number(r.path("confidence")),
                    text(r.path("reason"))));
        }
        return out;
    }

    private static List<AiEvidence> evidence(JsonNode node) {
        List<AiEvidence> out = new ArrayList<>();
        for (JsonNode e : node) {
            JsonNode idx = e.path("regionIndex");
            Integer regionIndex = idx.isIntegralNumber() ? idx.intValue() : null;
            out.add(new AiEvidence(text(e.path("sign")), text(e.path("detail")), regionIndex));
        }
        return out;
    }

    private static double number(JsonNode node) {
        return node.isNumber() ? node.doubleValue() : Double.NaN;
    }

    private static String text(JsonNode node) {
        if (!node.isString()) {
            return null;
        }
        String s = node.stringValue().trim();
        return s.isEmpty() ? null : s;
    }

    static ApiException badResponse() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "AI_BAD_RESPONSE",
                "AI trả về kết quả không đọc được. Vui lòng thử lại.");
    }

    static ApiException blocked() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "AI_BLOCKED",
                "AI từ chối phân tích ảnh này. Hãy thử với ảnh khác.");
    }
}
