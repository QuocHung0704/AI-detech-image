package aidetectimage.hungtruong.risk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.ai.RegionKind;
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
            double riskProbability,
            double confidence,
            double affectedAreaPercent,
            List<RegionDto> regions,
            List<EvidenceDto> evidence,
            String conclusion,
            List<String> recommendations) {}

    private record Candidate(int aiIndex, String label, RegionKind kind, double[][] polygon, double area,
            double confidence, String reason) {}

    public Assessment assess(AiAnalysis ai) {
        Verdict verdict = ai.verdict() == null ? Verdict.UNCERTAIN : ai.verdict();
        double probability = Double.isFinite(ai.probability()) ? PolygonMath.clamp01(ai.probability()) : 0;
        boolean notApplicable = verdict == Verdict.NOT_APPLICABLE;
        boolean noLandslide = verdict == Verdict.NO_LANDSLIDE || notApplicable || probability < MIN_PROBABILITY;

        List<Candidate> candidates = new ArrayList<>();
        if (!notApplicable && ai.regions() != null) {
            for (int i = 0; i < ai.regions().size(); i++) {
                AiRegion r = ai.regions().get(i);
                if (r == null) {
                    continue;
                }
                RegionKind kind = r.kind() == null ? RegionKind.LANDSLIDE : r.kind();
                if (kind == RegionKind.LANDSLIDE && noLandslide) {
                    continue;
                }
                double[][] polygon = PolygonMath.fitToBox(r.polygon(), r.box());
                double area = PolygonMath.areaPercent(polygon);
                if (polygon.length < 3 || area < MIN_REGION_AREA_PERCENT) {
                    continue;
                }
                double confidence = Double.isFinite(r.confidence()) ? PolygonMath.clamp01(r.confidence()) : probability;
                candidates.add(new Candidate(i, r.label(), kind, polygon, area, confidence, r.reason()));
            }
        }

        List<Candidate> slides = candidates.stream().filter(c -> c.kind() == RegionKind.LANDSLIDE).toList();
        double slideArea = Math.min(100, slides.stream().mapToDouble(Candidate::area).sum());
        RiskLevel areaLevel = levelFromArea(slideArea, slides.size());
        if (verdict == Verdict.UNCERTAIN && areaLevel.compareTo(RiskLevel.LOW) > 0) {
            areaLevel = RiskLevel.LOW;
        }

        RiskLevel aiLevel = aiRiskLevel(ai);
        RiskLevel level = notApplicable ? RiskLevel.NONE : max(areaLevel, aiLevel);
        double riskProbability = notApplicable ? 0 : riskProbability(ai, aiLevel, probability, !slides.isEmpty());

        List<RegionDto> regions = new ArrayList<>();
        Map<Integer, Integer> regionIdByAiIndex = new HashMap<>();
        for (Candidate c : candidates) {
            if (c.kind() == RegionKind.RISK && level == RiskLevel.NONE) {
                continue;
            }
            int id = regions.size() + 1;
            String label = c.label() == null || c.label().isBlank() ? "Vùng " + id : c.label();
            regions.add(new RegionDto(id, label, c.kind(), c.polygon(), c.area(), c.confidence(), c.reason()));
            regionIdByAiIndex.put(c.aiIndex(), id);
        }

        double confidence = slides.isEmpty()
                ? 1 - probability
                : slides.stream().mapToDouble(c -> c.confidence() * c.area()).sum()
                        / slides.stream().mapToDouble(Candidate::area).sum();

        List<EvidenceDto> evidence = new ArrayList<>();
        if (ai.evidence() != null) {
            for (AiEvidence e : ai.evidence()) {
                if (e == null || e.sign() == null || e.sign().isBlank()) {
                    continue;
                }
                Integer regionId = e.regionIndex() == null ? null : regionIdByAiIndex.get(e.regionIndex());
                evidence.add(new EvidenceDto(e.sign(), e.detail(), e.effect(), regionId));
            }
        }

        String conclusion;
        List<String> recommendations;
        if (notApplicable) {
            conclusion = RiskTexts.NOT_APPLICABLE_CONCLUSION;
            recommendations = RiskTexts.NOT_APPLICABLE_RECOMMENDATIONS;
        } else {
            conclusion = RiskTexts.conclusion(level, slides.size(), slideArea);
            recommendations = RiskTexts.recommendations(level);
            if (verdict == Verdict.UNCERTAIN) {
                List<String> withWarning = new ArrayList<>();
                withWarning.add(RiskTexts.UNCERTAIN_WARNING);
                withWarning.addAll(recommendations);
                recommendations = List.copyOf(withWarning);
            }
        }

        return new Assessment(level, verdict, probability, riskProbability, confidence, slideArea,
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

    public static RiskLevel levelFromRiskProbability(double p) {
        if (p < 0.1) {
            return RiskLevel.NONE;
        }
        if (p < 0.3) {
            return RiskLevel.LOW;
        }
        if (p < 0.6) {
            return RiskLevel.MEDIUM;
        }
        if (p < 0.85) {
            return RiskLevel.HIGH;
        }
        return RiskLevel.CRITICAL;
    }

    private static RiskLevel aiRiskLevel(AiAnalysis ai) {
        if (ai.riskLevel() != null) {
            return ai.riskLevel();
        }
        if (Double.isFinite(ai.riskProbability())) {
            return levelFromRiskProbability(PolygonMath.clamp01(ai.riskProbability()));
        }
        return null;
    }

    private static double riskProbability(AiAnalysis ai, RiskLevel aiLevel, double probability, boolean hasSlides) {
        double p;
        if (Double.isFinite(ai.riskProbability())) {
            p = PolygonMath.clamp01(ai.riskProbability());
        } else if (aiLevel != null) {
            p = typicalProbability(aiLevel);
        } else {
            p = probability;
        }
        return hasSlides ? Math.max(p, probability) : p;
    }

    private static double typicalProbability(RiskLevel level) {
        return switch (level) {
            case NONE -> 0.05;
            case LOW -> 0.2;
            case MEDIUM -> 0.45;
            case HIGH -> 0.72;
            case CRITICAL -> 0.9;
        };
    }

    private static RiskLevel max(RiskLevel a, RiskLevel b) {
        if (b == null) {
            return a;
        }
        return a.compareTo(b) >= 0 ? a : b;
    }
}
