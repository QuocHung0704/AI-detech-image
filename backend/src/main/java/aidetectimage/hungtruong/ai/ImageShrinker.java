package aidetectimage.hungtruong.ai;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import aidetectimage.hungtruong.common.ApiException;

public final class ImageShrinker {

    public record Image(byte[] bytes, String mimeType) {}

    private static final int[] MAX_SIDES = {2048, 1600, 1280, 1024};

    private ImageShrinker() {
    }

    public static Image fit(byte[] bytes, String mimeType, int maxBytes) {
        if (bytes.length <= maxBytes) {
            return new Image(bytes, mimeType);
        }
        BufferedImage source = decode(bytes);
        for (int maxSide : MAX_SIDES) {
            byte[] jpeg = toJpeg(scale(source, maxSide));
            if (jpeg.length <= maxBytes) {
                return new Image(jpeg, "image/jpeg");
            }
        }
        throw tooLarge();
    }

    private static BufferedImage decode(byte[] bytes) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            if (img == null) {
                throw tooLarge();
            }
            return img;
        } catch (IOException e) {
            throw tooLarge();
        }
    }

    private static BufferedImage scale(BufferedImage src, int maxSide) {
        double ratio = Math.min(1.0, (double) maxSide / Math.max(src.getWidth(), src.getHeight()));
        int w = Math.max(1, (int) Math.round(src.getWidth() * ratio));
        int h = Math.max(1, (int) Math.round(src.getHeight() * ratio));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static byte[] toJpeg(BufferedImage img) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.85f);
            writer.write(null, new IIOImage(img, null, null), param);
        } catch (IOException e) {
            throw tooLarge();
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    private static ApiException tooLarge() {
        return ApiException.payloadTooLarge("Ảnh quá lớn để AI phân tích. Hãy dùng ảnh JPG/PNG hoặc ảnh dưới 3MB.");
    }
}
