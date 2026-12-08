package aidetectimage.hungtruong.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;

import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.risk.RiskLevel;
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
                named(Verdict.class, result.path("verdict")),
                number(result.path("probability")),
                named(RiskLevel.class, result.path("riskLevel")),
                number(result.path("riskProbability")),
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

    private static <E extends Enum<E>> E named(Class<E> type, JsonNode node) {
        String v = text(node);
        if (v == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, v.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static List<AiRegion> regions(JsonNode node, double width, double height) {
        List<AiRegion> out = new ArrayList<>();
        for (JsonNode r : node) {
            boolean yFirst = r.has("box_2d");
            double[] box = yFirst ? box(r.path("box_2d"), width, height, true) : box(r.path("bbox_2d"), width, height, false);
            List<double[]> points = polygon(r.path("polygon"), yFirst, box, width, height);
            for (JsonNode p : r.path("points")) {
                addPoint(points, number(p.path("x")), number(p.path("y")), width, height);
            }
            RegionKind kind = named(RegionKind.class, r.path("kind"));
            out.add(new AiRegion(
                    text(r.path("label")),
                    kind == null ? RegionKind.LANDSLIDE : kind,
                    points.toArray(double[][]::new),
                    number(r.path("confidence")),
                    text(r.path("reason")),
                    box));
        }
        return out;
    }

    private static List<double[]> polygon(JsonNode node, boolean yFirst, double[] box, double width, double height) {
        List<double[]> declared = new ArrayList<>();
        List<double[]> swapped = new ArrayList<>();
        for (JsonNode p : node) {
            double a = number(p.path(0));
            double b = number(p.path(1));
            addPoint(declared, yFirst ? b : a, yFirst ? a : b, width, height);
            addPoint(swapped, yFirst ? a : b, yFirst ? b : a, width, height);
        }
        if (box != null && insideCount(swapped, box) > insideCount(declared, box)) {
            return swapped;
        }
        return declared;
    }

    private static int insideCount(List<double[]> points, double[] box) {
        double tolerance = 0.02;
        int count = 0;
        for (double[] p : points) {
            if (p[0] >= box[0] - tolerance && p[0] <= box[2] + tolerance
                    && p[1] >= box[1] - tolerance && p[1] <= box[3] + tolerance) {
                count++;
            }
        }
        return count;
    }

    private static void addPoint(List<double[]> points, double x, double y, double width, double height) {
        if (Double.isFinite(x) && Double.isFinite(y)) {
            points.add(new double[] {x / width, y / height});
        }
    }

    private static double[] box(JsonNode node, double width, double height, boolean yFirst) {
        if (!node.isArray() || node.size() != 4) {
            return null;
        }
        double x1 = number(node.path(yFirst ? 1 : 0));
        double y1 = number(node.path(yFirst ? 0 : 1));
        double x2 = number(node.path(yFirst ? 3 : 2));
        double y2 = number(node.path(yFirst ? 2 : 3));
        if (!Double.isFinite(x1) || !Double.isFinite(y1) || !Double.isFinite(x2) || !Double.isFinite(y2)) {
            return null;
        }
        return new double[] {
                Math.min(x1, x2) / width, Math.min(y1, y2) / height, Math.max(x1, x2) / width, Math.max(y1, y2) / height};
    }

    private static List<AiEvidence> evidence(JsonNode node) {
        List<AiEvidence> out = new ArrayList<>();
        for (JsonNode e : node) {
            JsonNode idx = e.path("regionIndex");
            Integer regionIndex = idx.isIntegralNumber() ? idx.intValue() : null;
            out.add(new AiEvidence(text(e.path("sign")), text(e.path("detail")),
                    named(Effect.class, e.path("effect")), regionIndex));
        }
        return out;
    }

    private static double number(JsonNode node) {
        return node.isNumber() ? node.doubleValue() : Double.NaN;
    }
}
