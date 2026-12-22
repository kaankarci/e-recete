package model.response;

import lombok.Getter;
import model.enums.ErrorMessages;

@Getter
public class ApiErrorResponse {
    private final Long errorCode;
    private final String errorMessage;

    public ApiErrorResponse(ErrorMessages error) {
        this.errorCode = error.getErrorCode();
        this.errorMessage = error.getErrorMessage();
    }
}
