package aidetectimage.hungtruong.analysis;

import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.config.AppProperties;

@Component
public class ImageValidator {

    private final Tika tika = new Tika();
    private final AppProperties.Upload upload;

    public ImageValidator(AppProperties props) {
        this.upload = props.upload();
    }

    public String validateAndDetectMime(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw ApiException.badRequest("FILE_EMPTY", "File ảnh rỗng. Hãy chọn lại ảnh khác.");
        }
        if (bytes.length > upload.maxBytes()) {
            throw ApiException.payloadTooLarge("Ảnh vượt quá dung lượng cho phép (tối đa 10MB).");
        }
        String mime = tika.detect(bytes);
        if (!upload.allowedTypes().contains(mime)) {
            throw ApiException.unsupportedMediaType("Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP.");
        }
        return mime;
    }
}
