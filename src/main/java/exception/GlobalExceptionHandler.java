package exception;

import jakarta.persistence.OptimisticLockException;
import lombok.extern.slf4j.Slf4j;
import model.enums.ErrorMessages;
import model.response.ApiErrorResponse;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(OperationResultException.class)
    public ResponseEntity<ApiErrorResponse> operationResult(OperationResultException error) {
        log.warn("İşlem hatası: {}", error.getErrorCode());
        if (ErrorMessages.NO_ACTIVE_PRESCRIPTION.getErrorCode().equals(error.getErrorCode())) {
            return buildErrorResponse(HttpStatus.NOT_FOUND, ErrorMessages.NO_ACTIVE_PRESCRIPTION);
        }
        if (ErrorMessages.PATIENT_NOT_FOUND.getErrorCode().equals(error.getErrorCode())) {
            return buildErrorResponse(HttpStatus.NOT_FOUND, ErrorMessages.PATIENT_NOT_FOUND);
        }
        if (ErrorMessages.PRESCRIPTION_NOT_FOUND.getErrorCode().equals(error.getErrorCode())) {
            return buildErrorResponse(HttpStatus.NOT_FOUND, ErrorMessages.PRESCRIPTION_NOT_FOUND);
        }
        if (ErrorMessages.PRESCRIPTION_CANCELLED.getErrorCode().equals(error.getErrorCode())) {
            return buildErrorResponse(HttpStatus.CONFLICT, ErrorMessages.PRESCRIPTION_CANCELLED);
        }
        if (ErrorMessages.CREATE_ERROR.getErrorCode().equals(error.getErrorCode())) {
            return buildErrorResponse(HttpStatus.CONFLICT, ErrorMessages.CREATE_ERROR);
        }
        return buildErrorResponse(HttpStatus.CONFLICT, ErrorMessages.HTTP_ERROR);
    }

    @ExceptionHandler({OptimisticLockException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<ApiErrorResponse> concurrentUpdate() {
        return buildErrorResponse(HttpStatus.CONFLICT, ErrorMessages.CONCURRENT_UPDATE);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> validationFailed(MethodArgumentNotValidException error) {
        // Only log validation rule names, never field values or exception messages.
        log.warn("HTTP 400: {} validation errors, rules={}", error.getErrorCount(),
                error.getFieldErrors().stream().map(field -> field.getCode()).distinct().toList());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ErrorMessages.VALIDATION_ERROR);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiErrorResponse> invalidRequest(Exception error) {
        log.warn("HTTP 400: {}", error.getClass().getSimpleName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ErrorMessages.INVALID_REQUEST);
    }

    private ResponseEntity<ApiErrorResponse> buildErrorResponse(HttpStatus status, ErrorMessages error) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(new ApiErrorResponse(error));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleException(Exception error) {
        if (error instanceof ErrorResponse response) {
            return ResponseEntity.status(response.getStatusCode()).headers(response.getHeaders())
                    .contentType(MediaType.APPLICATION_JSON).body(new ApiErrorResponse(ErrorMessages.HTTP_ERROR));
        }
        log.error("HTTP 500: {}", error.getClass().getSimpleName());
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessages.INTERNAL_ERROR);
    }
}
