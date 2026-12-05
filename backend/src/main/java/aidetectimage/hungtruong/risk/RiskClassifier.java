package aidetectimage.hungtruong.risk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.analysis.dto.EvidenceDto;
import aidetectimage.hungtruong.analysis.dto.RegionDto;

@Component
public class RiskClassifier {

    public static final double MIN_PROBABILITY = 0.35;
    public static final double MIN_REGION_AREA_PERCENT = 0.3;

    public record Assessment(
            RiskLevel level,
            Verdict verdict,
            double probability,
            double confidence,
            double affectedAreaPercent,
            List<RegionDto> regions,
            List<EvidenceDto> evidence,
            String conclusion,
            List<String> recommendations) {}

    public Assessment assess(AiAnalysis ai) {
        Verdict verdict = ai.verdict() == null ? Verdict.UNCERTAIN : ai.verdict();
        double probability = Double.isFinite(ai.probability()) ? PolygonMath.clamp01(ai.probability()) : 0;
        boolean noLandslide = verdict == Verdict.NO_LANDSLIDE
                || verdict == Verdict.NOT_APPLICABLE
                || probability < MIN_PROBABILITY;

        List<RegionDto> regions = new ArrayList<>();
        Map<Integer, Integer> regionIdByAiIndex = new HashMap<>();
        if (!noLandslide && ai.regions() != null) {
            for (int i = 0; i < ai.regions().size(); i++) {
                AiRegion r = ai.regions().get(i);
                if (r == null) {
                    continue;
                }
                double[][] polygon = PolygonMath.fitToBox(r.polygon(), r.box());
                double area = PolygonMath.areaPercent(polygon);
                if (polygon.length < 3 || area < MIN_REGION_AREA_PERCENT) {
                    continue;
                }
                int id = regions.size() + 1;
                String label = r.label() == null || r.label().isBlank() ? "Vùng " + id : r.label();
                double confidence = Double.isFinite(r.confidence()) ? PolygonMath.clamp01(r.confidence()) : probability;
                regions.add(new RegionDto(id, label, polygon, area, confidence, r.reason()));
                regionIdByAiIndex.put(i, id);
            }
        }

        double area = Math.min(100, regions.stream().mapToDouble(RegionDto::areaPercent).sum());
        RiskLevel level = levelFromArea(area, regions.size());
        if (verdict == Verdict.UNCERTAIN && level.compareTo(RiskLevel.LOW) > 0) {
            level = RiskLevel.LOW;
        }

        double confidence = regions.isEmpty()
                ? 1 - probability
                : regions.stream().mapToDouble(r -> r.confidence() * r.areaPercent()).sum()
                        / regions.stream().mapToDouble(RegionDto::areaPercent).sum();

        List<EvidenceDto> evidence = new ArrayList<>();
        if (ai.evidence() != null) {
            for (AiEvidence e : ai.evidence()) {
                if (e == null || e.sign() == null || e.sign().isBlank()) {
                    continue;
                }
                Integer regionId = e.regionIndex() == null ? null : regionIdByAiIndex.get(e.regionIndex());
                evidence.add(new EvidenceDto(e.sign(), e.detail(), regionId));
            }
        }

        String conclusion;
        List<String> recommendations;
        if (verdict == Verdict.NOT_APPLICABLE) {
            conclusion = RiskTexts.NOT_APPLICABLE_CONCLUSION;
            recommendations = RiskTexts.NOT_APPLICABLE_RECOMMENDATIONS;
        } else {
            conclusion = RiskTexts.conclusion(level, regions.size(), area);
            recommendations = RiskTexts.recommendations(level);
            if (verdict == Verdict.UNCERTAIN) {
                List<String> withWarning = new ArrayList<>();
                withWarning.add(RiskTexts.UNCERTAIN_WARNING);
                withWarning.addAll(recommendations);
                recommendations = List.copyOf(withWarning);
            }
        }

        return new Assessment(level, verdict, probability, confidence, area,
                List.copyOf(regions), List.copyOf(evidence), conclusion, recommendations);
    }

    public static RiskLevel levelFromArea(double areaPercent, int regionCount) {
        if (regionCount == 0) {
            return RiskLevel.NONE;
        }
        if (areaPercent < 3) {
            return RiskLevel.LOW;
        }
        if (areaPercent < 10) {
            return RiskLevel.MEDIUM;
        }
        if (areaPercent < 25) {
            return RiskLevel.HIGH;
        }
        return RiskLevel.CRITICAL;
    }
}
