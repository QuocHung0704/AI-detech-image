package aidetectimage.hungtruong.eval;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.ai.Prompts;
import aidetectimage.hungtruong.ai.RegionKind;
import aidetectimage.hungtruong.ai.VisionAnalyzer;
import aidetectimage.hungtruong.ai.gemini.GeminiAnalyzer;
import aidetectimage.hungtruong.ai.groq.GroqAnalyzer;
import aidetectimage.hungtruong.analysis.dto.RegionDto;
import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.config.AppProperties;
import aidetectimage.hungtruong.risk.PolygonMath;
import aidetectimage.hungtruong.risk.RiskClassifier;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfSystemProperty(named = "eval", matches = "true")
class LandslideEval {

    private static final int GRID = 300;
    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Set<String> LANDSLIDE_VERDICTS = Set.of("LANDSLIDE", "UNCERTAIN");

    record Item(String id, Path file, String expected, List<double[][]> truth) {}

    record Run(Item item, int run, String verdict, double probability, String risk, double iouFinal,
            double iouPolygon, double iouBox, double areaPercent, long ms, Integer outputTokens, String error) {}

    @Test
    void evaluate() throws Exception {
        Path backend = Path.of("").toAbsolutePath();
        Path root = backend.getParent();
        Map<String, String> env = readEnv(backend.resolve(".env"));
        String provider = setting("eval.provider", "AI_PROVIDER", env, "groq");
        String modelOverride = System.getProperty("eval.model", "");
        if (!modelOverride.isBlank()) {
            env.put(provider.equals("groq") ? "GROQ_MODEL" : "GEMINI_MODEL", modelOverride);
        }
        String promptVersion = setting("eval.prompt", "AI_PROMPT_VERSION", env, Prompts.DEFAULT_VERSION);
        int runs = Integer.getInteger("eval.runs", 2);
        int pauseSeconds = Integer.getInteger("eval.pause", provider.equals("groq") ? 40 : 5);
        String only = System.getProperty("eval.only", "");

        VisionAnalyzer analyzer = analyzer(provider, promptVersion, env);
        String model = provider.equals("groq") ? env.getOrDefault("GROQ_MODEL", "qwen/qwen3.8-27b")
                : env.getOrDefault("GEMINI_MODEL", "gemini-3.5-flash");
        List<Item> items = readDataset(root, only);

        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"));
        Path out = root.resolve("eval/runs").resolve(stamp + "_" + provider + "_" + promptVersion
                + (modelOverride.isBlank() ? "" : "_" + modelOverride.replace('/', '-')));
        Files.createDirectories(out);

        RiskClassifier classifier = new RiskClassifier();
        List<Run> results = new ArrayList<>();
        boolean first = true;
        for (Item item : items) {
            byte[] bytes = Files.readAllBytes(item.file());
            String mime = mime(item.file());
            for (int run = 1; run <= runs; run++) {
                if (!first) {
                    Thread.sleep(Duration.ofSeconds(pauseSeconds));
                }
                first = false;
                Run r = runOnce(analyzer, classifier, item, run, bytes, mime, out);
                results.add(r);
                System.out.println(line(r));
            }
        }

        String report = report(provider, model, promptVersion, runs, results);
        Files.writeString(out.resolve("report.md"), report, StandardCharsets.UTF_8);
        System.out.println(report);
        System.out.println("Báo cáo: " + out.resolve("report.md"));
    }

    private static Run runOnce(VisionAnalyzer analyzer, RiskClassifier classifier, Item item, int run, byte[] bytes,
            String mime, Path out) throws Exception {
        long started = System.nanoTime();
        AiAnalysis ai;
        try {
            ai = analyzeWithQuotaWait(analyzer, bytes, mime);
        } catch (ApiException e) {
            return new Run(item, run, "LỖI", 0, "", 0, 0, 0, 0, 0, null, e.code());
        }
        long ms = (System.nanoTime() - started) / 1_000_000;

        RiskClassifier.Assessment assessment = classifier.assess(ai);
        List<double[][]> finals = assessment.regions().stream().filter(r -> r.kind() == RegionKind.LANDSLIDE)
                .map(RegionDto::polygon).toList();
        List<double[][]> riskZones = assessment.regions().stream().filter(r -> r.kind() == RegionKind.RISK)
                .map(RegionDto::polygon).toList();
        String risk = String.format(Locale.ROOT, "%s %.2f", assessment.level(), assessment.riskProbability());
        List<double[][]> polygons = new ArrayList<>();
        List<double[][]> boxes = new ArrayList<>();
        for (AiRegion region : ai.regions() == null ? List.<AiRegion>of() : ai.regions()) {
            if (region.kind() == RegionKind.RISK) {
                continue;
            }
            double[][] p = PolygonMath.clamp(region.polygon());
            if (p.length >= 3) {
                polygons.add(p);
            }
            if (region.box() != null) {
                double[] b = region.box();
                boxes.add(PolygonMath.fitToBox(new double[0][], b));
            }
        }

        boolean scored = !item.truth().isEmpty();
        double iouFinal = scored ? iou(item.truth(), finals) : Double.NaN;
        double iouPolygon = scored ? iou(item.truth(), polygons) : Double.NaN;
        double iouBox = scored ? iou(item.truth(), boxes) : Double.NaN;
        double area = finals.stream().mapToDouble(PolygonMath::areaPercent).sum();

        drawOverlay(item, run, item.truth(), finals, riskZones, boxes, out);
        return new Run(item, run, ai.verdict() == null ? "?" : ai.verdict().name(), ai.probability(), risk, iouFinal,
                iouPolygon, iouBox, area, ms, outputTokens(ai.rawResponse()), null);
    }

    private static AiAnalysis analyzeWithQuotaWait(VisionAnalyzer analyzer, byte[] bytes, String mime)
            throws InterruptedException {
        for (int attempt = 1; ; attempt++) {
            try {
                return analyzer.analyze(bytes, mime);
            } catch (ApiException e) {
                boolean retryable = "AI_QUOTA_EXCEEDED".equals(e.code()) || "AI_UNAVAILABLE".equals(e.code());
                if (!retryable || attempt >= Integer.getInteger("eval.attempts", 3)) {
                    throw e;
                }
                System.out.println("  " + e.code() + ", đợi 65s rồi thử lại");
                Thread.sleep(Duration.ofSeconds(65));
            }
        }
    }

    static double iou(List<double[][]> a, List<double[][]> b) {
        int inter = 0;
        int union = 0;
        for (int gy = 0; gy < GRID; gy++) {
            for (int gx = 0; gx < GRID; gx++) {
                double x = (gx + 0.5) / GRID;
                double y = (gy + 0.5) / GRID;
                boolean inA = insideAny(a, x, y);
                boolean inB = insideAny(b, x, y);
                if (inA && inB) {
                    inter++;
                }
                if (inA || inB) {
                    union++;
                }
            }
        }
        return union == 0 ? 0 : (double) inter / union;
    }

    private static boolean insideAny(List<double[][]> polygons, double x, double y) {
        for (double[][] p : polygons) {
            if (inside(p, x, y)) {
                return true;
            }
        }
        return false;
    }

    private static boolean inside(double[][] p, double x, double y) {
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            if ((p[i][1] > y) != (p[j][1] > y)
                    && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) {
                in = !in;
            }
        }
        return in;
    }

    private static void drawOverlay(Item item, int run, List<double[][]> truth, List<double[][]> finals,
            List<double[][]> riskZones, List<double[][]> boxes, Path out) throws IOException {
        BufferedImage src = ImageIO.read(item.file().toFile());
        if (src == null) {
            return;
        }
        double scale = Math.min(1.0, 1200.0 / Math.max(src.getWidth(), src.getHeight()));
        int w = (int) Math.round(src.getWidth() * scale);
        int h = (int) Math.round(src.getHeight() * scale);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(src, 0, 0, w, h, null);
        float stroke = Math.max(3f, w / 300f);
        draw(g, truth, w, h, new Color(34, 197, 94), new BasicStroke(stroke));
        draw(g, boxes, w, h, new Color(250, 204, 21), new BasicStroke(stroke / 1.5f, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER, 10f, new float[] {12f, 8f}, 0f));
        draw(g, riskZones, w, h, new Color(249, 115, 22), new BasicStroke(stroke));
        draw(g, finals, w, h, new Color(239, 68, 68), new BasicStroke(stroke));
        g.dispose();
        ImageIO.write(img, "png", out.resolve(item.id() + "-" + run + ".png").toFile());
    }

    private static void draw(Graphics2D g, List<double[][]> polygons, int w, int h, Color color, BasicStroke stroke) {
        g.setColor(color);
        g.setStroke(stroke);
        for (double[][] p : polygons) {
            Polygon poly = new Polygon();
            for (double[] pt : p) {
                poly.addPoint((int) Math.round(pt[0] * w), (int) Math.round(pt[1] * h));
            }
            g.drawPolygon(poly);
        }
    }

    private static String report(String provider, String model, String promptVersion, int runs, List<Run> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Đánh giá AI khoanh vùng sạt lở\n\n");
        sb.append("- Nhà cung cấp: `").append(provider).append("` · model `").append(model).append("` · prompt `")
                .append(promptVersion).append("` · ").append(runs).append(" lần mỗi ảnh\n");
        sb.append("- IoU = diện tích giao / diện tích hợp giữa vùng AI và vùng chuẩn (1 là trùng hoàn toàn). ")
                .append("`IoU hiển thị` là vùng người dùng thấy; `chỉ đa giác` và `chỉ khung` để so cách trả lời.\n");
        sb.append("- IoU chỉ tính vùng đã sạt (LANDSLIDE); vùng có nguy cơ (RISK) không có vùng chuẩn nên không tính.\n");
        sb.append("- `Nguy cơ` = mức nguy cơ cuối cùng và khả năng xảy ra sạt lở mà người dùng thấy.\n");
        sb.append("- Ảnh vẽ vùng: xanh lá = vùng chuẩn, đỏ = vùng đã sạt, cam = vùng có nguy cơ, vàng nét đứt = khung AI.\n\n");
        sb.append("| Ảnh | Lần | Kết luận AI | Xác suất | Nguy cơ | IoU hiển thị | Chỉ đa giác | Chỉ khung | Diện tích | Thời gian | Token ra |\n");
        sb.append("|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Run r : results) {
            sb.append("| ").append(r.item().id()).append(" | ").append(r.run()).append(" | ")
                    .append(r.error() != null ? "lỗi " + r.error() : r.verdict() + verdictMark(r)).append(" | ")
                    .append(r.error() != null ? "" : fmt(r.probability())).append(" | ")
                    .append(r.risk()).append(" | ")
                    .append(fmt(r.iouFinal())).append(" | ").append(fmt(r.iouPolygon())).append(" | ")
                    .append(fmt(r.iouBox())).append(" | ")
                    .append(r.error() != null ? "" : String.format(Locale.ROOT, "%.1f%%", r.areaPercent())).append(" | ")
                    .append(r.error() != null ? "" : String.format(Locale.ROOT, "%.1fs", r.ms() / 1000.0)).append(" | ")
                    .append(r.outputTokens() == null ? "" : r.outputTokens()).append(" |\n");
        }

        sb.append("\n## Tổng hợp theo ảnh\n\n| Ảnh | Kết luận đúng | IoU hiển thị TB | Chỉ đa giác TB | Chỉ khung TB |\n|---|---|---|---|---|\n");
        Map<String, List<Run>> byItem = new LinkedHashMap<>();
        results.forEach(r -> byItem.computeIfAbsent(r.item().id(), k -> new ArrayList<>()).add(r));
        byItem.forEach((id, rs) -> sb.append("| ").append(id).append(" | ").append(correct(rs)).append("/")
                .append(rs.size()).append(" | ").append(fmt(mean(rs, Run::iouFinal))).append(" | ")
                .append(fmt(mean(rs, Run::iouPolygon))).append(" | ").append(fmt(mean(rs, Run::iouBox))).append(" |\n"));

        long ok = results.stream().filter(r -> r.error() == null).count();
        sb.append("\n**Toàn bộ:** kết luận đúng ").append(correct(results)).append("/").append(results.size())
                .append(" · lỗi ").append(results.size() - ok).append(" · IoU hiển thị TB ")
                .append(fmt(mean(results, Run::iouFinal))).append(" · chỉ đa giác TB ")
                .append(fmt(mean(results, Run::iouPolygon))).append(" · chỉ khung TB ")
                .append(fmt(mean(results, Run::iouBox))).append("\n");
        return sb.toString();
    }

    private static String verdictMark(Run r) {
        return verdictOk(r) ? " ✓" : " ✗";
    }

    private static boolean verdictOk(Run r) {
        if (r.error() != null) {
            return false;
        }
        if (r.item().expected().equals("LANDSLIDE")) {
            return LANDSLIDE_VERDICTS.contains(r.verdict());
        }
        return r.item().expected().equals(r.verdict());
    }

    private static long correct(List<Run> rs) {
        return rs.stream().filter(LandslideEval::verdictOk).count();
    }

    private static double mean(List<Run> rs, java.util.function.ToDoubleFunction<Run> f) {
        return rs.stream().filter(r -> r.error() == null).mapToDouble(f).filter(Double::isFinite).average()
                .orElse(Double.NaN);
    }

    private static String fmt(double v) {
        return Double.isFinite(v) ? String.format(Locale.ROOT, "%.2f", v) : "";
    }

    private static String line(Run r) {
        if (r.error() != null) {
            return r.item().id() + " #" + r.run() + " lỗi " + r.error();
        }
        return String.format(Locale.ROOT, "%s #%d %s p=%.2f nguy cơ=%s IoU hiển thị=%s đa giác=%s khung=%s %.1fs",
                r.item().id(), r.run(), r.verdict(), r.probability(), r.risk(), fmt(r.iouFinal()), fmt(r.iouPolygon()),
                fmt(r.iouBox()),
                r.ms() / 1000.0);
    }

    private static Integer outputTokens(String raw) {
        if (raw == null) {
            return null;
        }
        JsonNode root = MAPPER.readTree(raw);
        JsonNode groq = root.path("usage").path("completion_tokens");
        if (groq.isNumber()) {
            return groq.intValue();
        }
        JsonNode gemini = root.path("usageMetadata").path("candidatesTokenCount");
        return gemini.isNumber() ? gemini.intValue() : null;
    }

    private static VisionAnalyzer analyzer(String provider, String promptVersion, Map<String, String> env) {
        Duration timeout = Duration.ofSeconds(90);
        AppProperties.Gemini gemini = new AppProperties.Gemini(env.get("GEMINI_API_KEY"),
                env.getOrDefault("GEMINI_MODEL", "gemini-3.5-flash"), timeout);
        AppProperties.Groq groq = new AppProperties.Groq(env.get("GROQ_API_KEY"),
                env.getOrDefault("GROQ_MODEL", "qwen/qwen3.8-27b"), timeout);
        AppProperties props = new AppProperties(null, new AppProperties.Ai(provider, null, promptVersion, gemini, groq), null, null);
        return switch (provider) {
            case "groq" -> new GroqAnalyzer(props, MAPPER);
            case "gemini" -> new GeminiAnalyzer(props, MAPPER);
            default -> throw new IllegalArgumentException("eval.provider phải là groq hoặc gemini");
        };
    }

    private static List<Item> readDataset(Path root, String only) throws IOException {
        JsonNode ds = MAPPER.readTree(Files.readString(root.resolve("eval/dataset.json"), StandardCharsets.UTF_8));
        List<String> wanted = only.isBlank() ? List.of() : Arrays.stream(only.split(",")).map(String::trim).toList();
        List<Item> items = new ArrayList<>();
        for (JsonNode n : ds.path("images")) {
            String id = n.path("id").stringValue();
            if (!wanted.isEmpty() && !wanted.contains(id)) {
                continue;
            }
            Path file = root.resolve(n.path("file").stringValue());
            if (!Files.exists(file)) {
                System.out.println("Bỏ qua " + id + ": không có " + file);
                continue;
            }
            List<double[][]> truth = new ArrayList<>();
            for (JsonNode region : n.path("regions")) {
                List<double[]> pts = new ArrayList<>();
                for (JsonNode p : region) {
                    pts.add(new double[] {p.path(0).doubleValue(), p.path(1).doubleValue()});
                }
                truth.add(pts.toArray(double[][]::new));
            }
            items.add(new Item(id, file, n.path("expected").stringValue(), truth));
        }
        return items;
    }

    private static Map<String, String> readEnv(Path file) throws IOException {
        Map<String, String> env = new LinkedHashMap<>();
        if (!Files.exists(file)) {
            return env;
        }
        for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            int eq = l.indexOf('=');
            if (eq > 0 && !l.startsWith("#")) {
                String v = l.substring(eq + 1).trim();
                if (!v.isEmpty()) {
                    env.put(l.substring(0, eq).trim(), v);
                }
            }
        }
        return env;
    }

    private static String setting(String property, String envName, Map<String, String> env, String fallback) {
        String p = System.getProperty(property);
        if (p != null && !p.isBlank()) {
            return p.trim();
        }
        return env.getOrDefault(envName, fallback);
    }

    private static String mime(Path file) {
        String n = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return n.endsWith(".png") ? "image/png" : n.endsWith(".webp") ? "image/webp" : "image/jpeg";
    }
}
