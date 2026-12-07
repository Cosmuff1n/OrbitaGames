package cl.orbitagames.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DownstreamUnavailableException.class)
    public ResponseEntity<Map<String, Object>> unavailable(DownstreamUnavailableException caughtException) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE", "Servicio temporalmente no disponible.");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, ResponseStatusException.class})
    public ResponseEntity<Map<String, Object>> invalid(Exception caughtException) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Solicitud inválida.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception caughtException) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "No fue posible completar la operación.");
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String code, String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("code", code);
        response.put("message", message);
        response.put("timestamp", Instant.now().toString());
        return ResponseEntity.status(status).body(response);
    }
}
