package in.parkease.shared.exception;

import in.parkease.shared.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ParkEaseException.class)
    public ResponseEntity<ApiResponse<Void>> handle(ParkEaseException exception) {
        return ResponseEntity.status(exception.getHttpStatus())
            .body(ApiResponse.error(exception.getErrorCode(), exception.getMessage()));
    }
}
