package aidetectimage.hungtruong.risk;

import java.util.List;
import java.util.Locale;

public final class RiskTexts {

    public static final String UNCERTAIN_WARNING =
            "AI chưa chắc chắn về kết luận này. Cần chuyên gia kiểm tra thực địa trước khi ra quyết định.";

    public static final String NOT_APPLICABLE_CONCLUSION =
            "Ảnh không phải ảnh địa hình hoặc hiện trường nên hệ thống không đánh giá được nguy cơ sạt lở.";

    public static final List<String> NOT_APPLICABLE_RECOMMENDATIONS = List.of(
            "Hãy tải lên ảnh chụp sườn dốc, mái taluy, khu vực đồi núi hoặc ảnh flycam của hiện trường.");

    private RiskTexts() {
    }

    public static String conclusion(RiskLevel level, int regionCount, double areaPercent) {
        String area = String.format(Locale.ROOT, "%.1f", areaPercent);
        int n = regionCount;
        return switch (level) {
            case NONE -> "Hệ thống không phát hiện vùng đất trượt, vết nứt hay khối đất đá bị bóc lộ đáng kể trong ảnh. "
                    + "Bề mặt địa hình được đánh giá là ổn định tại thời điểm chụp.";
            case LOW -> "Phát hiện " + n + " vùng có dấu hiệu sạt lở nhỏ, chiếm khoảng " + area + "% diện tích ảnh. "
                    + "Sạt lở mang tính cục bộ, chưa ảnh hưởng nhiều đến kết cấu sườn dốc nhưng cần được theo dõi, "
                    + "đặc biệt trong mùa mưa.";
            case MEDIUM -> "Phát hiện " + n + " vùng sạt lở với tổng diện tích khoảng " + area + "% ảnh. "
                    + "Lớp phủ thực vật bị bóc tách, lộ đất đá bề mặt — có nguy cơ mở rộng nếu tiếp tục mưa lớn kéo dài.";
            case HIGH -> "Phát hiện " + n + " vùng sạt lở lớn, chiếm khoảng " + area + "% diện tích ảnh. "
                    + "Khối đất đá dịch chuyển rõ rệt, có khả năng ảnh hưởng tới giao thông và công trình lân cận. "
                    + "Cần cảnh báo và hạn chế tiếp cận khu vực.";
            case CRITICAL -> "Phát hiện " + n + " vùng sạt lở nghiêm trọng, chiếm tới " + area + "% diện tích ảnh. "
                    + "Sườn dốc mất ổn định trên diện rộng, nguy cơ sạt lở tiếp diễn rất cao. "
                    + "Khuyến nghị sơ tán và phong toả khu vực ngay lập tức.";
        };
    }

    public static List<String> recommendations(RiskLevel level) {
        return switch (level) {
            case NONE -> List.of(
                    "Tiếp tục giám sát định kỳ, đặc biệt sau các đợt mưa lớn.",
                    "Duy trì lớp phủ thực vật và hệ thống thoát nước hiện có.");
            case LOW -> List.of(
                    "Cắm biển cảnh báo tại khu vực có dấu hiệu sạt lở.",
                    "Kiểm tra hệ thống thoát nước mặt trên đỉnh sườn dốc.",
                    "Chụp ảnh theo dõi lại sau 1–2 tuần để so sánh diễn biến.");
            case MEDIUM -> List.of(
                    "Thông báo chính quyền địa phương và đơn vị quản lý.",
                    "Khảo sát hiện trường, đo đạc vết nứt và độ dịch chuyển.",
                    "Hạn chế phương tiện tải trọng lớn đi qua chân dốc.",
                    "Gia cố tạm thời bằng bao tải cát, rãnh thoát nước.");
            case HIGH -> List.of(
                    "Phát cảnh báo khẩn cho người dân và phương tiện trong khu vực.",
                    "Phân luồng, hạn chế giao thông qua đoạn bị ảnh hưởng.",
                    "Huy động lực lượng chuyên môn khảo sát địa chất ngay.",
                    "Chuẩn bị phương án sơ tán các hộ dân lân cận.");
            case CRITICAL -> List.of(
                    "Sơ tán khẩn cấp người dân trong bán kính nguy hiểm.",
                    "Phong toả hoàn toàn khu vực và tuyến đường liên quan.",
                    "Báo cáo ngay Ban chỉ huy Phòng chống thiên tai cấp tỉnh.",
                    "Triển khai quan trắc liên tục (drone / cảm biến) 24/7.");
        };
    }
}
