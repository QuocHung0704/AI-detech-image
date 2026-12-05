package aidetectimage.hungtruong.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import aidetectimage.hungtruong.TestImages;

class ImageShrinkerTest {

    @Test
    void smallImageIsKeptAsIs() {
        byte[] png = TestImages.encode("png");

        ImageShrinker.Image out = ImageShrinker.fit(png, "image/png", 1024 * 1024);

        assertThat(out.bytes()).isSameAs(png);
        assertThat(out.mimeType()).isEqualTo("image/png");
    }

    @Test
    void largeImageIsDownscaledToJpeg() throws Exception {
        BufferedImage noisy = new BufferedImage(3000, 2000, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(1);
        for (int y = 0; y < noisy.getHeight(); y++) {
            for (int x = 0; x < noisy.getWidth(); x++) {
                noisy.setRGB(x, y, random.nextInt(0xFFFFFF));
            }
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(noisy, "png", png);
        int limit = 3 * 1024 * 1024;
        assertThat(png.size()).isGreaterThan(limit);

        ImageShrinker.Image out = ImageShrinker.fit(png.toByteArray(), "image/png", limit);

        assertThat(out.mimeType()).isEqualTo("image/jpeg");
        assertThat(out.bytes().length).isLessThanOrEqualTo(limit);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(out.bytes()));
        assertThat(Math.max(decoded.getWidth(), decoded.getHeight())).isLessThanOrEqualTo(2048);
    }

    @Test
    void undecodableLargeImageIsRejected() {
        byte[] junk = new byte[2000];

        assertThatThrownBy(() -> ImageShrinker.fit(junk, "image/webp", 1000))
                .extracting("code").isEqualTo("FILE_TOO_LARGE");
    }
}
