package aidetectimage.hungtruong.ai;

import java.util.List;

import aidetectimage.hungtruong.risk.RiskLevel;

public record AiAnalysis(
        Verdict verdict,
        double probability,
        RiskLevel riskLevel,
        double riskProbability,
        List<AiRegion> regions,
        List<AiEvidence> evidence,
        String explanation,
        String imageNotes,
        String provider,
        String modelName,
        String rawResponse) {

    public AiAnalysis(Verdict verdict, double probability, List<AiRegion> regions, List<AiEvidence> evidence,
            String explanation, String imageNotes, String provider, String modelName, String rawResponse) {
        this(verdict, probability, null, Double.NaN, regions, evidence, explanation, imageNotes, provider, modelName,
                rawResponse);
    }

    public record AiRegion(String label, RegionKind kind, double[][] polygon, double confidence, String reason,
            double[] box) {

        public AiRegion(String label, double[][] polygon, double confidence, String reason, double[] box) {
            this(label, RegionKind.LANDSLIDE, polygon, confidence, reason, box);
        }

        public AiRegion(String label, double[][] polygon, double confidence, String reason) {
            this(label, RegionKind.LANDSLIDE, polygon, confidence, reason, null);
        }
    }

    public record AiEvidence(String sign, String detail, Effect effect, Integer regionIndex) {

        public AiEvidence(String sign, String detail, Integer regionIndex) {
            this(sign, detail, null, regionIndex);
        }
    }
}
