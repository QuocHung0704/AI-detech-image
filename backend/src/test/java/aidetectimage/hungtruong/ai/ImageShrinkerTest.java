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

        ImageShrinker.Image out = ImageShrinker.fit(png, "image/png", 1024 * 1024, 1000);

        assertThat(out.bytes()).isSameAs(png);
        assertThat(out.mimeType()).isEqualTo("image/png");
        assertThat(out.width()).isEqualTo(64);
        assertThat(out.height()).isEqualTo(48);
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

        ImageShrinker.Image out = ImageShrinker.fit(png.toByteArray(), "image/png", limit, 2048);

        assertThat(out.mimeType()).isEqualTo("image/jpeg");
        assertThat(out.bytes().length).isLessThanOrEqualTo(limit);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(out.bytes()));
        assertThat(Math.max(decoded.getWidth(), decoded.getHeight())).isLessThanOrEqualTo(2048);
        assertThat(out.width()).isEqualTo(decoded.getWidth());
        assertThat(out.height()).isEqualTo(decoded.getHeight());
    }

    @Test
    void wideImageIsResizedToMaxSideEvenWhenSmallInBytes() throws Exception {
        BufferedImage wide = new BufferedImage(2000, 1334, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream jpg = new ByteArrayOutputStream();
        ImageIO.write(wide, "jpg", jpg);

        ImageShrinker.Image out = ImageShrinker.fit(jpg.toByteArray(), "image/jpeg", 3 * 1024 * 1024, 1000);

        assertThat(out.width()).isEqualTo(1000);
        assertThat(out.height()).isEqualTo(667);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(out.bytes()));
        assertThat(decoded.getWidth()).isEqualTo(1000);
    }

    @Test
    void undecodableSmallImageIsSentAsIsWithoutSize() {
        byte[] junk = new byte[500];

        ImageShrinker.Image out = ImageShrinker.fit(junk, "image/webp", 1000, 1000);

        assertThat(out.bytes()).isSameAs(junk);
        assertThat(out.width()).isZero();
    }

    @Test
    void undecodableLargeImageIsRejected() {
        byte[] junk = new byte[2000];

        assertThatThrownBy(() -> ImageShrinker.fit(junk, "image/webp", 1000, 1000))
                .extracting("code").isEqualTo("FILE_TOO_LARGE");
    }
}
