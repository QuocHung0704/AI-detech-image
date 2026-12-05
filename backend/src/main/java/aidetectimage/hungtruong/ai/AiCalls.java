package aidetectimage.hungtruong.ai;

import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import aidetectimage.hungtruong.common.ApiException;

public final class AiCalls {

    private static final Logger log = LoggerFactory.getLogger(AiCalls.class);

    private static final int MAX_ATTEMPTS = 2;
    private static final Duration MAX_RATE_LIMIT_WAIT = Duration.ofSeconds(10);
    private static final Pattern TRY_AGAIN = Pattern.compile("try again in ([0-9.]+)(ms|s)");

    private AiCalls() {
    }

    public static AiAnalysis withRetry(String provider, Duration retryDelay, Supplier<AiAnalysis> call) {
        for (int attempt = 1; ; attempt++) {
            boolean last = attempt >= MAX_ATTEMPTS;
            try {
                return call.get();
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (status == 429) {
                    Duration wait = retryAfter(e);
                    if (!last && wait != null && wait.compareTo(MAX_RATE_LIMIT_WAIT) <= 0) {
                        log.info("{} chạm giới hạn tốc độ, đợi {} ms rồi thử lại", provider, wait.toMillis());
                        pause(wait.plusMillis(250));
                        continue;
                    }
                    log.warn("{} hết hạn mức: {}", provider, shorten(e.getResponseBodyAsString()));
                    throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_QUOTA_EXCEEDED",
                            "AI đang hết lượt phân tích miễn phí. Vui lòng thử lại sau ít phút.");
                }
                if (e.getStatusCode().is5xxServerError() && !last) {
                    log.warn("{} lỗi {} ở lần {}, thử lại", provider, status, attempt);
                    pause(retryDelay);
                    continue;
                }
                if (e.getStatusCode().is5xxServerError()) {
                    throw ApiException.serviceUnavailable("AI đang quá tải. Vui lòng thử lại sau.");
                }
                log.error("{} từ chối yêu cầu ({}): {}", provider, status, shorten(e.getResponseBodyAsString()));
                throw ApiException.serviceUnavailable("Hệ thống AI tạm thời không dùng được. Vui lòng thử lại sau.");
            } catch (ResourceAccessException e) {
                boolean timeout = NestedExceptionUtils.getRootCause(e) instanceof HttpTimeoutException;
                if (!timeout && !last) {
                    log.warn("Kết nối tới {} bị ngắt ở lần {}, thử lại: {}", provider, attempt, e.getMessage());
                    pause(retryDelay);
                    continue;
                }
                log.warn("Không gọi được {}: {}", provider, e.getMessage());
                throw ApiException.serviceUnavailable(
                        "AI phản hồi quá lâu hoặc không kết nối được. Vui lòng thử lại sau.");
            } catch (ApiException e) {
                if (!AnswerParser.BAD_RESPONSE.equals(e.code()) || last) {
                    throw e;
                }
                log.warn("{} trả JSON không hợp lệ ở lần {}, thử lại", provider, attempt);
            }
        }
    }

    static Duration retryAfter(RestClientResponseException e) {
        String header = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
        if (header != null) {
            try {
                return Duration.ofMillis(Math.round(Double.parseDouble(header.trim()) * 1000));
            } catch (NumberFormatException ignored) {
            }
        }
        Matcher m = TRY_AGAIN.matcher(e.getResponseBodyAsString());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            return Duration.ofMillis(Math.round("ms".equals(m.group(2)) ? v : v * 1000));
        }
        return null;
    }

    private static void pause(Duration delay) {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.serviceUnavailable("AI đang quá tải. Vui lòng thử lại sau.");
        }
    }

    public static JdkClientHttpRequestFactory requestFactory(Duration timeout) {
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(timeout == null ? Duration.ofSeconds(90) : timeout);
        return factory;
    }

    public static String shorten(String s) {
        return s == null || s.length() <= 500 ? s : s.substring(0, 500) + "...";
    }
}
