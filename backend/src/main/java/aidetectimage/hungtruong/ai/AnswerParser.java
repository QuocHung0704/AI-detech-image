package aidetectimage.hungtruong.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;

import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.common.ApiException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class AnswerParser {

    public static final String BAD_RESPONSE = "AI_BAD_RESPONSE";

    private final ObjectMapper mapper;

    public AnswerParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public JsonNode read(String json) {
        if (json == null || json.isBlank()) {
            throw badResponse();
        }
        try {
            return mapper.readTree(json);
        } catch (JacksonException e) {
            throw badResponse();
        }
    }

    public AiAnalysis parse(String answer, String provider, String modelName, String rawResponse) {
        return parse(answer, provider, modelName, rawResponse, Prompts.NORMALIZED_SCALE, Prompts.NORMALIZED_SCALE);
    }

    public AiAnalysis parse(String answer, String provider, String modelName, String rawResponse,
            double width, double height) {
        JsonNode result = read(stripFence(answer == null ? "" : answer.trim()));
        if (!result.isObject() || !result.has("verdict")) {
            throw badResponse();
        }
        return new AiAnalysis(
                verdict(result.path("verdict")),
                number(result.path("probability")),
                regions(result.path("regions"), width, height),
                evidence(result.path("evidence")),
                text(result.path("explanation")),
                text(result.path("imageNotes")),
                provider,
                modelName,
                rawResponse);
    }

    public static String text(JsonNode node) {
        if (!node.isString()) {
            return null;
        }
        String s = node.stringValue().trim();
        return s.isEmpty() ? null : s;
    }

    public static ApiException badResponse() {
        return new ApiException(HttpStatus.BAD_GATEWAY, BAD_RESPONSE,
                "AI trả về kết quả không đọc được. Vui lòng thử lại.");
    }

    public static ApiException blocked() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "AI_BLOCKED",
                "AI từ chối phân tích ảnh này. Hãy thử với ảnh khác.");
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
            return Verdict.valueOf(v.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static List<AiRegion> regions(JsonNode node, double width, double height) {
        List<AiRegion> out = new ArrayList<>();
        for (JsonNode r : node) {
            List<double[]> points = new ArrayList<>();
            for (JsonNode p : r.path("points")) {
                double x = number(p.path("x"));
                double y = number(p.path("y"));
                if (Double.isFinite(x) && Double.isFinite(y)) {
                    points.add(new double[] {x / width, y / height});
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
}
