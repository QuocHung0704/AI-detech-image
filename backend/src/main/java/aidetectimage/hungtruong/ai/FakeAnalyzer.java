package aidetectimage.hungtruong.ai;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import aidetectimage.hungtruong.ai.AiAnalysis.AiEvidence;
import aidetectimage.hungtruong.ai.AiAnalysis.AiRegion;
import aidetectimage.hungtruong.risk.RiskLevel;

@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "fake", matchIfMissing = true)
public class FakeAnalyzer implements VisionAnalyzer {

    static final double[][] MUD_CREEK_POLYGON = {
            {0.3, 0.0}, {0.62, 0.0}, {0.66, 0.25}, {0.72, 0.45}, {0.75, 0.66}, {0.7, 0.8},
            {0.58, 0.89}, {0.44, 0.86}, {0.33, 0.76}, {0.27, 0.62}, {0.26, 0.45}, {0.28, 0.2},
    };

    @Override
    public AiAnalysis analyze(byte[] image, String mimeType) {
        AiRegion slide = new AiRegion(
                "Khối trượt chính",
                MUD_CREEK_POLYGON,
                0.961,
                "Mảng đất đá trơ, không còn thảm thực vật, kéo dài từ đỉnh sườn xuống chân dốc.");

        List<AiEvidence> evidence = List.of(
                new AiEvidence("Vết trượt lộ đất/đá trơ trên sườn dốc",
                        "Bề mặt đất màu nâu xám bị bóc lộ hoàn toàn trên diện rộng.", Effect.RAISES, 0),
                new AiEvidence("Ranh giới đứt gãy thảm thực vật",
                        "Mép vùng cây bụi bị cắt đột ngột dọc hai bên khối trượt.", Effect.RAISES, 0),
                new AiEvidence("Khối đất đá tích tụ ở chân dốc",
                        "Vật liệu trượt dồn xuống, lấn ra mép nước ở phía dưới.", Effect.RAISES, 0),
                new AiEvidence("Hai bên sườn còn cây bụi phủ kín",
                        "Phần sườn ngoài khối trượt vẫn còn thảm cây giữ đất, chưa thấy vết nứt mới.", Effect.LOWERS,
                        null));

        return new AiAnalysis(
                Verdict.LANDSLIDE,
                0.93,
                RiskLevel.CRITICAL,
                0.95,
                List.of(slide),
                evidence,
                "Ảnh cho thấy một khối trượt lớn trên sườn dốc ven biển. Thảm thực vật bị bóc mất trên một dải rộng, "
                        + "lộ ra đất đá trơ với ranh giới sắc nét so với vùng cây còn nguyên. Ở chân dốc có khối vật liệu "
                        + "tích tụ, phù hợp với đất đá đã dịch chuyển từ phía trên xuống. Các dấu hiệu này không giống "
                        + "ruộng cày hay đất san lấp vì nằm trên sườn dốc và có hình dạng dòng chảy.",
                "Kết quả giả lập (FakeAnalyzer), dùng để thử luồng dữ liệu; chưa phải AI thật.",
                "fake",
                "fake-mud-creek",
                null);
    }
}
