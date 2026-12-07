package cl.orbitagames.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalAccessFilter extends OncePerRequestFilter {

    private final String bffKey;
    private final String ordersKey;

    public InternalAccessFilter(@Value("${internal.bff.key}") String bffKey,
            @Value("${internal.orders.key}") String ordersKey) {
        this.bffKey = bffKey;
        this.ordersKey = ordersKey;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (request.getRequestURI().equals("/actuator/health")) {
            filterChain.doFilter(request, response);
            return;
        }
        String provided = request.getHeader("X-Internal-Key");
        boolean fromBff = matches(bffKey, provided);
        boolean fromOrders = matches(ordersKey, provided);
        boolean claimsOnly = request.getRequestURI().startsWith("/internal/claims");
        boolean authorized = claimsOnly ? fromOrders : fromBff;
        if (!authorized) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":\"INTERNAL_ACCESS_DENIED\",\"message\":\"Acceso interno denegado.\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean matches(String expected, String provided) {
        return provided != null && !expected.isBlank() && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8));
    }
}
