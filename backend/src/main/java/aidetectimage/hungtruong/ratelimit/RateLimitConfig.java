package aidetectimage.hungtruong.ratelimit;

import java.time.Clock;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import aidetectimage.hungtruong.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class RateLimitConfig implements WebMvcConfigurer {

    private final RateLimiter limiter;

    public RateLimitConfig(AppProperties props) {
        this.limiter = new RateLimiter(props.rateLimit(), Clock.systemUTC());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if ("POST".equals(request.getMethod())) {
                    limiter.acquire(request.getRemoteAddr());
                }
                return true;
            }
        }).addPathPatterns("/api/analyses");
    }
}
