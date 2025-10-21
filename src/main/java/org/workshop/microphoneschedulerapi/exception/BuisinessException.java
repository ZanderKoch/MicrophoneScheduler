package org.workshop.microphoneschedulerapi.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

@AllArgsConstructor
@Getter
public class BuisinessException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;
    private final Map<String, Object> params;
}
