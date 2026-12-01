package aidetectimage.hungtruong.ai;

public interface VisionAnalyzer {

    AiAnalysis analyze(byte[] image, String mimeType);
}
