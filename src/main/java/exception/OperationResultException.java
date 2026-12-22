package exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import model.enums.ErrorMessages;

@Getter
@AllArgsConstructor
public class OperationResultException extends RuntimeException {
    private final Long errorCode;
    private final String errorMessage;

    public OperationResultException(ErrorMessages error) {
        this.errorCode = error.getErrorCode();
        this.errorMessage = error.getErrorMessage();
    }
}
