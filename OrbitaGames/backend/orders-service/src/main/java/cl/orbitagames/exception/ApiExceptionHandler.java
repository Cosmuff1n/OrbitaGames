package cl.orbitagames.exception;

import cl.orbitagames.dto.ApiError;
import java.time.Instant;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiError> domain(DomainException caughtException) {
        return ResponseEntity.status(caughtException.getStatus())
                .body(new ApiError(caughtException.getCode(), caughtException.getMessage(), Instant.now()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException caughtException) {
        return ResponseEntity.badRequest().body(new ApiError("INVALID_REQUEST", "Revisa los datos del checkout.", Instant.now()));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> database(DataAccessException caughtException) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("ORDER_CONFLICT", "Otra operación está procesándose; reintenta con la misma clave.", Instant.now()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> internal(Exception caughtException) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL_ERROR", "Error al procesar el pedido.", Instant.now()));
    }
}
