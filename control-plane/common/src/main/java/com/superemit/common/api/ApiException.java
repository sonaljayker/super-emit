package com.superemit.common.api;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String errorType;

    public ApiException(HttpStatus status, String message) {
        this(status, "https://super-emit.com/errors/" + status.name().toLowerCase().replace('_', '-'), message);
    }

    public ApiException(HttpStatus status, String errorType, String message) {
        super(message);
        this.status = status;
        this.errorType = errorType;
    }
}
