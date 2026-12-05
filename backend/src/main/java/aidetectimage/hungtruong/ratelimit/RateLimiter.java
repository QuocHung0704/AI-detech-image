package aidetectimage.hungtruong.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import aidetectimage.hungtruong.config.AppProperties;

public class RateLimiter {

    static final String PER_IP = "TOO_MANY_REQUESTS";
    static final String TOTAL = "DAILY_LIMIT_REACHED";

    private static final Duration MINUTE = Duration.ofMinutes(1);
    private static final Duration DAY = Duration.ofDays(1);
    private static final int CLEANUP_EVERY = 500;

    private final AppProperties.RateLimit limits;
    private final Clock clock;
    private final Map<String, Window> minute = new HashMap<>();
    private final Map<String, Window> day = new HashMap<>();
    private Window total;
    private long calls;

    public RateLimiter(AppProperties.RateLimit limits, Clock clock) {
        this.limits = limits == null ? new AppProperties.RateLimit(0, 0, 0) : limits;
        this.clock = clock;
    }

    public synchronized void acquire(String ip) {
        Instant now = clock.instant();
        if (++calls % CLEANUP_EVERY == 0) {
            minute.values().removeIf(w -> w.expired(now));
            day.values().removeIf(w -> w.expired(now));
        }
        Window m = current(minute, ip, MINUTE, now);
        Window d = current(day, ip, DAY, now);
        if (total == null || total.expired(now)) {
            total = new Window(now.plus(DAY));
        }
        if (full(m, limits.perMinute())) {
            throw limited(PER_IP, "Bạn đã gửi " + limits.perMinute() + " ảnh trong 1 phút", m, now);
        }
        if (full(d, limits.perDay())) {
            throw limited(PER_IP, "Bạn đã dùng hết " + limits.perDay() + " lượt phân tích trong 24 giờ", d, now);
        }
        if (full(total, limits.totalPerDay())) {
            throw limited(TOTAL, "Hệ thống đã dùng hết lượt phân tích miễn phí trong ngày", total, now);
        }
        m.count++;
        d.count++;
        total.count++;
    }

    private static Window current(Map<String, Window> windows, String ip, Duration length, Instant now) {
        Window w = windows.get(ip);
        if (w == null || w.expired(now)) {
            w = new Window(now.plus(length));
            windows.put(ip, w);
        }
        return w;
    }

    private static boolean full(Window w, int limit) {
        return limit > 0 && w.count >= limit;
    }

    private static RateLimitedException limited(String code, String reason, Window w, Instant now) {
        long seconds = Math.max(1, (Duration.between(now, w.end).toMillis() + 999) / 1000);
        return new RateLimitedException(code, reason + ". Vui lòng thử lại sau " + waitText(seconds) + ".", seconds);
    }

    static String waitText(long seconds) {
        if (seconds < 60) {
            return seconds + " giây";
        }
        long minutes = (seconds + 59) / 60;
        if (minutes < 60) {
            return minutes + " phút";
        }
        long hours = minutes / 60;
        long rest = minutes % 60;
        return rest == 0 ? hours + " giờ" : hours + " giờ " + rest + " phút";
    }

    private static final class Window {
        private final Instant end;
        private int count;

        Window(Instant end) {
            this.end = end;
        }

        boolean expired(Instant now) {
            return !now.isBefore(end);
        }
    }
}
