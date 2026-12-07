package aidetectimage.hungtruong.risk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;

import org.junit.jupiter.api.Test;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.ai.Effect;
import aidetectimage.hungtruong.ai.FakeAnalyzer;
import aidetectimage.hungtruong.ai.RegionKind;
import aidetectimage.hungtruong.ai.Verdict;

class RiskClassifierTest {

    private final RiskClassifier classifier = new RiskClassifier();

    private static final double[][] TINY = {{0.1, 0.1}, {0.12, 0.1}, {0.12, 0.12}};
    private static final double[][] SQUARE_20 = {{0.0, 0.0}, {0.2, 0.0}, {0.2, 0.2}, {0.0, 0.2}};

    private static AiAnalysis ai(Verdict verdict, double probability, List<AiRegion> regions, List<AiEvidence> evidence) {
        return new AiAnalysis(verdict, probability, regions, evidence, "giải thích", null, "test", "test", null);
    }

    @Test
    void mudCreekIsCritical() {
        AiAnalysis ai = new FakeAnalyzer().analyze(new byte[0], "image/jpeg");

        RiskClassifier.Assessment a = classifier.assess(ai);

        assertThat(a.level()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(a.affectedAreaPercent()).isCloseTo(34.5, within(0.1));
        assertThat(a.regions()).hasSize(1);
        assertThat(a.confidence()).isCloseTo(0.961, within(1e-9));
        assertThat(a.evidence()).filteredOn(e -> e.effect() == Effect.RAISES)
                .allMatch(e -> Integer.valueOf(1).equals(e.regionId()));
        assertThat(a.riskProbability()).isCloseTo(0.95, within(1e-9));
        assertThat(a.conclusion()).contains("34.5%");
    }

    @Test
    void polygonIsClippedIntoBox() {
        double[][] poly = {{0.1, 0.1}, {0.6, 0.1}, {0.6, 0.6}, {0.1, 0.6}};
        double[] box = {0.2, 0.2, 0.6, 0.6};

        double[][] fitted = PolygonMath.fitToBox(poly, box);

        assertThat(fitted[0]).containsExactly(0.2, 0.2);
        assertThat(PolygonMath.areaPercent(fitted)).isCloseTo(16, within(1e-9));
    }

    @Test
    void thinPolygonFallsBackToBox() {
        double[][] sliver = {{0.2, 0.2}, {0.6, 0.2}, {0.6, 0.25}, {0.2, 0.25}};
        double[] box = {0.2, 0.2, 0.6, 0.8};

        double[][] fitted = PolygonMath.fitToBox(sliver, box);

        assertThat(fitted).hasNumberOfRows(4);
        assertThat(PolygonMath.areaPercent(fitted)).isCloseTo(24, within(1e-9));
    }

    @Test
    void narrowDiagonalGullyKeepsItsShape() {
        double[][] gully = {{0.6, 0.2}, {0.66, 0.2}, {0.92, 0.75}, {0.86, 0.75}};
        double[] box = {0.6, 0.2, 0.92, 0.75};

        double[][] fitted = PolygonMath.fitToBox(gully, box);

        assertThat(fitted).hasNumberOfRows(4);
        assertThat(fitted[2]).containsExactly(0.92, 0.75);
        assertThat(PolygonMath.areaPercent(fitted)).isCloseTo(3.3, within(1e-9));
    }

    @Test
    void missingPolygonUsesBoxAndMissingBoxKeepsPolygon() {
        assertThat(PolygonMath.areaPercent(PolygonMath.fitToBox(new double[0][], new double[] {0, 0, 0.5, 0.5})))
                .isCloseTo(25, within(1e-9));
        assertThat(PolygonMath.fitToBox(SQUARE_20, null)).hasNumberOfRows(4);
        AiAnalysis ai = ai(Verdict.LANDSLIDE, 0.9,
                List.of(new AiRegion("x", new double[0][], 0.8, null, new double[] {0.0, 0.0, 0.5, 0.4})), List.of());
        assertThat(classifier.assess(ai).affectedAreaPercent()).isCloseTo(20, within(1e-9));
    }

    @Test
    void thresholdsMatchFrontend() {
        assertThat(RiskClassifier.levelFromArea(0, 0)).isEqualTo(RiskLevel.NONE);
        assertThat(RiskClassifier.levelFromArea(2.9, 1)).isEqualTo(RiskLevel.LOW);
        assertThat(RiskClassifier.levelFromArea(3, 1)).isEqualTo(RiskLevel.MEDIUM);
        assertThat(RiskClassifier.levelFromArea(17.7, 3)).isEqualTo(RiskLevel.HIGH);
        assertThat(RiskClassifier.levelFromArea(25, 1)).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test
    void noLandslideDropsRegions() {
        AiAnalysis ai = ai(Verdict.NO_LANDSLIDE, 0.1, List.of(new AiRegion("x", SQUARE_20, 0.9, null)), List.of());

        RiskClassifier.Assessment a = classifier.assess(ai);

        assertThat(a.level()).isEqualTo(RiskLevel.NONE);
        assertThat(a.regions()).isEmpty();
        assertThat(a.confidence()).isCloseTo(0.9, within(1e-9));
    }

    @Test
    void lowProbabilityIsNoneEvenIfLandslide() {
        AiAnalysis ai = ai(Verdict.LANDSLIDE, 0.2, List.of(new AiRegion("x", SQUARE_20, 0.9, null)), List.of());

        assertThat(classifier.assess(ai).level()).isEqualTo(RiskLevel.NONE);
    }

    @Test
    void uncertainIsCappedAtLowWithWarning() {
        AiAnalysis ai = ai(Verdict.UNCERTAIN, 0.6, List.of(new AiRegion("x", SQUARE_20, 0.7, null)), List.of());

        RiskClassifier.Assessment a = classifier.assess(ai);

        assertThat(a.affectedAreaPercent()).isCloseTo(4.0, within(1e-9));
        assertThat(a.level()).isEqualTo(RiskLevel.LOW);
        assertThat(a.recommendations().getFirst()).isEqualTo(RiskTexts.UNCERTAIN_WARNING);
    }

    @Test
    void notApplicableHasOwnConclusion() {
        RiskClassifier.Assessment a = classifier.assess(ai(Verdict.NOT_APPLICABLE, 0, List.of(), List.of()));

        assertThat(a.level()).isEqualTo(RiskLevel.NONE);
        assertThat(a.conclusion()).isEqualTo(RiskTexts.NOT_APPLICABLE_CONCLUSION);
    }

    @Test
    void clampsCoordinatesAndDropsTinyOrBrokenRegionsThenRemapsEvidence() {
        double[][] outOfRange = {{-0.5, -0.5}, {0.2, -1}, {0.2, 0.2}, {-3, 0.2}};
        double[][] twoPoints = {{0.1, 0.1}, {0.5, 0.5}};
        AiAnalysis ai = ai(Verdict.LANDSLIDE, 0.9,
                List.of(
                        new AiRegion("nhỏ", TINY, 0.9, null),
                        new AiRegion("", outOfRange, 0.8, "lý do"),
                        new AiRegion("hỏng", twoPoints, 0.8, null)),
                List.of(
                        new AiEvidence("dấu hiệu A", "chi tiết", 1),
                        new AiEvidence("dấu hiệu B", "chi tiết", 0),
                        new AiEvidence(" ", "bỏ", null)));

        RiskClassifier.Assessment a = classifier.assess(ai);

        assertThat(a.regions()).hasSize(1);
        assertThat(a.regions().getFirst().id()).isEqualTo(1);
        assertThat(a.regions().getFirst().label()).isEqualTo("Vùng 1");
        assertThat(a.regions().getFirst().areaPercent()).isCloseTo(4.0, within(1e-9));
        assertThat(a.evidence()).hasSize(2);
        assertThat(a.evidence().get(0).regionId()).isEqualTo(1);
        assertThat(a.evidence().get(1).regionId()).isNull();
    }

    private static AiAnalysis predicted(Verdict verdict, double probability, RiskLevel riskLevel, double riskProbability,
            List<AiRegion> regions) {
        return new AiAnalysis(verdict, probability, riskLevel, riskProbability, regions,
                List.of(new AiEvidence("Taluy dựng đứng", "chi tiết", Effect.RAISES, 0)),
                "giải thích", null, "test", "test", null);
    }

    @Test
    void noLandslideYetButRiskyTerrainUsesPredictedLevelWithoutDrawingRiskZones() {
        AiRegion risk = new AiRegion("Đoạn taluy có vết nứt", RegionKind.RISK, SQUARE_20, 0.7, "nứt", null);

        RiskClassifier.Assessment a = classifier.assess(predicted(Verdict.NO_LANDSLIDE, 0.1, RiskLevel.HIGH, 0.7,
                List.of(risk)));

        assertThat(a.level()).isEqualTo(RiskLevel.HIGH);
        assertThat(a.riskProbability()).isCloseTo(0.7, within(1e-9));
        assertThat(a.affectedAreaPercent()).isZero();
        assertThat(a.regions()).isEmpty();
        assertThat(a.evidence().getFirst().regionId()).isNull();
        assertThat(a.conclusion()).startsWith("Chưa thấy sạt lở đã xảy ra").contains("cao");
    }

    @Test
    void riskZonesAreNeverDrawnNextToSlides() {
        AiRegion slide = new AiRegion("Rãnh xói bên trái", SQUARE_20, 0.9, null);
        AiRegion risk = new AiRegion("Đoạn taluy đất trống phía trên", RegionKind.RISK, SQUARE_20, 0.7, null, null);

        RiskClassifier.Assessment a = classifier.assess(predicted(Verdict.LANDSLIDE, 0.9, RiskLevel.HIGH, 0.8,
                List.of(slide, risk)));

        assertThat(a.regions()).singleElement().satisfies(r -> {
            assertThat(r.kind()).isEqualTo(RegionKind.LANDSLIDE);
            assertThat(r.label()).isEqualTo("Rãnh xói bên trái");
        });
        assertThat(a.level()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    void stableTerrainDropsRiskRegionsAndExplainsLowRisk() {
        AiRegion risk = new AiRegion("x", RegionKind.RISK, SQUARE_20, 0.4, null, null);

        RiskClassifier.Assessment a = classifier.assess(predicted(Verdict.NO_LANDSLIDE, 0.05, RiskLevel.NONE, 0.03,
                List.of(risk)));

        assertThat(a.level()).isEqualTo(RiskLevel.NONE);
        assertThat(a.regions()).isEmpty();
        assertThat(a.riskProbability()).isCloseTo(0.03, within(1e-9));
        assertThat(a.conclusion()).contains("ổn định");
    }

    @Test
    void largeSlideOutranksLowPredictionAndRaisesRiskProbability() {
        RiskClassifier.Assessment a = classifier.assess(predicted(Verdict.LANDSLIDE, 0.9, RiskLevel.LOW, 0.2,
                List.of(new AiRegion("x", SQUARE_20, 0.9, null))));

        assertThat(a.level()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(a.riskProbability()).isCloseTo(0.9, within(1e-9));
        assertThat(a.conclusion()).startsWith("Phát hiện 1 vùng sạt lở");
    }

    @Test
    void predictionOutranksSmallSlide() {
        double[][] small = {{0.0, 0.0}, {0.1, 0.0}, {0.1, 0.1}, {0.0, 0.1}};

        RiskClassifier.Assessment a = classifier.assess(predicted(Verdict.LANDSLIDE, 0.9, RiskLevel.CRITICAL, 0.92,
                List.of(new AiRegion("x", small, 0.9, null))));

        assertThat(a.level()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(a.affectedAreaPercent()).isCloseTo(1, within(1e-9));
    }

    @Test
    void missingRiskLevelFallsBackToRiskProbabilityThenToOldBehaviour() {
        assertThat(classifier.assess(predicted(Verdict.NO_LANDSLIDE, 0.1, null, 0.65, List.of())).level())
                .isEqualTo(RiskLevel.HIGH);
        RiskClassifier.Assessment legacy = classifier.assess(ai(Verdict.NO_LANDSLIDE, 0.1, List.of(), List.of()));
        assertThat(legacy.level()).isEqualTo(RiskLevel.NONE);
        assertThat(legacy.riskProbability()).isCloseTo(0.1, within(1e-9));
    }

    @Test
    void notApplicableIgnoresPrediction() {
        RiskClassifier.Assessment a = classifier.assess(predicted(Verdict.NOT_APPLICABLE, 0, RiskLevel.HIGH, 0.7,
                List.of(new AiRegion("x", RegionKind.RISK, SQUARE_20, 0.7, null, null))));

        assertThat(a.level()).isEqualTo(RiskLevel.NONE);
        assertThat(a.riskProbability()).isZero();
        assertThat(a.regions()).isEmpty();
    }
}
