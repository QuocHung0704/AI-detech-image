package aidetectimage.hungtruong.ai;

import java.util.List;

public record AiAnalysis(
        Verdict verdict,
        double probability,
        List<AiRegion> regions,
        List<AiEvidence> evidence,
        String explanation,
        String imageNotes,
        String provider,
        String modelName,
        String rawResponse) {

    public record AiRegion(String label, double[][] polygon, double confidence, String reason, double[] box) {

        public AiRegion(String label, double[][] polygon, double confidence, String reason) {
            this(label, polygon, confidence, reason, null);
        }
    }

    public record AiEvidence(String sign, String detail, Integer regionIndex) {}
}
