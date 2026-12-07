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

    public InternalAccessFilter(@Value("${internal.bff.key}") String bffKey) {
        this.bffKey = bffKey;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (request.getRequestURI().equals("/actuator/health")) {
            filterChain.doFilter(request, response);
            return;
        }
        String provided = request.getHeader("X-Internal-Key");
        boolean allowed = provided != null && !bffKey.isBlank() && MessageDigest.isEqual(
                bffKey.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8));
        if (!allowed) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":\"INTERNAL_ACCESS_DENIED\",\"message\":\"Acceso interno denegado.\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
