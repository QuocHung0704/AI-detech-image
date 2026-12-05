package aidetectimage.hungtruong.ai;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import aidetectimage.hungtruong.common.ApiException;

public final class ImageShrinker {

    public record Image(byte[] bytes, String mimeType, int width, int height) {}

    private static final double[] STEPS = {1.0, 0.8, 0.64, 0.5};

    private ImageShrinker() {
    }

    public static Image fit(byte[] bytes, String mimeType, int maxBytes, int maxSide) {
        int[] size = dimensions(bytes);
        boolean known = size[0] > 0 && size[1] > 0;
        if (bytes.length <= maxBytes && (!known || Math.max(size[0], size[1]) <= maxSide)) {
            return new Image(bytes, mimeType, size[0], size[1]);
        }
        BufferedImage source = decode(bytes);
        for (double step : STEPS) {
            BufferedImage scaled = scale(source, (int) Math.round(maxSide * step));
            byte[] jpeg = toJpeg(scaled);
            if (jpeg.length <= maxBytes) {
                return new Image(jpeg, "image/jpeg", scaled.getWidth(), scaled.getHeight());
            }
        }
        throw tooLarge();
    }

    static int[] dimensions(byte[] bytes) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) {
                return new int[] {0, 0};
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                return new int[] {reader.getWidth(0), reader.getHeight(0)};
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            return new int[] {0, 0};
        }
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
