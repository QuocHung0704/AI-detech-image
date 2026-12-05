package aidetectimage.hungtruong.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import aidetectimage.hungtruong.config.AppProperties;

class RateLimiterTest {

    static final class MovableClock extends Clock {
        Instant now = Instant.parse("2026-12-05T10:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MovableClock clock = new MovableClock();

    private RateLimiter limiter(int perMinute, int perDay, int total) {
        return new RateLimiter(new AppProperties.RateLimit(perMinute, perDay, total), clock);
    }

    @Test
    void blocksAfterPerMinuteLimitAndResetsAfterAMinute() {
        RateLimiter limiter = limiter(2, 0, 0);
        limiter.acquire("1.1.1.1");
        clock.advance(Duration.ofSeconds(20));
        limiter.acquire("1.1.1.1");

        assertThatThrownBy(() -> limiter.acquire("1.1.1.1"))
                .isInstanceOfSatisfying(RateLimitedException.class, e -> {
                    assertThat(e.code()).isEqualTo(RateLimiter.PER_IP);
                    assertThat(e.retryAfterSeconds()).isEqualTo(40);
                    assertThat(e.getMessage()).contains("2 ảnh trong 1 phút").contains("40 giây");
                });

        clock.advance(Duration.ofSeconds(40));
        assertThatCode(() -> limiter.acquire("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void countsEachIpSeparately() {
        RateLimiter limiter = limiter(1, 0, 0);
        limiter.acquire("1.1.1.1");

        assertThatCode(() -> limiter.acquire("2.2.2.2")).doesNotThrowAnyException();
        assertThatThrownBy(() -> limiter.acquire("1.1.1.1")).isInstanceOf(RateLimitedException.class);
    }

    @Test
    void blocksAfterPerDayLimit() {
        RateLimiter limiter = limiter(0, 2, 0);
        limiter.acquire("1.1.1.1");
        clock.advance(Duration.ofHours(1));
        limiter.acquire("1.1.1.1");

        assertThatThrownBy(() -> limiter.acquire("1.1.1.1"))
                .isInstanceOfSatisfying(RateLimitedException.class, e -> {
                    assertThat(e.retryAfterSeconds()).isEqualTo(Duration.ofHours(23).toSeconds());
                    assertThat(e.getMessage()).contains("2 lượt phân tích trong 24 giờ").contains("23 giờ");
                });

        clock.advance(Duration.ofHours(23));
        assertThatCode(() -> limiter.acquire("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void blocksEveryoneAfterTotalLimit() {
        RateLimiter limiter = limiter(0, 0, 2);
        limiter.acquire("1.1.1.1");
        limiter.acquire("2.2.2.2");

        assertThatThrownBy(() -> limiter.acquire("3.3.3.3"))
                .isInstanceOfSatisfying(RateLimitedException.class,
                        e -> assertThat(e.code()).isEqualTo(RateLimiter.TOTAL));
    }

    @Test
    void rejectedRequestsDoNotUseUpOtherLimits() {
        RateLimiter limiter = limiter(1, 0, 2);
        limiter.acquire("1.1.1.1");
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> limiter.acquire("1.1.1.1")).isInstanceOf(RateLimitedException.class);
        }

        assertThatCode(() -> limiter.acquire("2.2.2.2")).doesNotThrowAnyException();
    }

    @Test
    void zeroMeansNoLimit() {
        RateLimiter limiter = limiter(0, 0, 0);

        assertThatCode(() -> {
            for (int i = 0; i < 1000; i++) {
                limiter.acquire("1.1.1.1");
            }
        }).doesNotThrowAnyException();
    }

    @Test
    void formatsWaitInVietnamese() {
        assertThat(RateLimiter.waitText(5)).isEqualTo("5 giây");
        assertThat(RateLimiter.waitText(61)).isEqualTo("2 phút");
        assertThat(RateLimiter.waitText(3600)).isEqualTo("1 giờ");
        assertThat(RateLimiter.waitText(3 * 3600 + 125)).isEqualTo("3 giờ 3 phút");
    }
}
