package cl.orbitagames.exception;

import cl.orbitagames.dto.ApiError;
import java.time.Instant;
import org.springframework.http.*;
import org.springframework.dao.DataIntegrityViolationException;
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
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException caughtException) {
        return ResponseEntity.badRequest().body(new ApiError("INVALID_PROFILE", "Datos de perfil inválidos.", Instant.now()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> duplicate(DataIntegrityViolationException caughtException) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("PROFILE_CONFLICT", "El perfil ya está registrado.", Instant.now()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception caughtException) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL_ERROR", "No fue posible modificar el perfil.", Instant.now()));
    }
}
