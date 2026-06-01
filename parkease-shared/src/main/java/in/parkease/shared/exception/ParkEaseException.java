package in.parkease.shared.exception;

import org.springframework.http.HttpStatus;

public class ParkEaseException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    public ParkEaseException(String errorCode, HttpStatus httpStatus, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
