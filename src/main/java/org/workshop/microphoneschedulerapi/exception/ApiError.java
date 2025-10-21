package org.workshop.microphoneschedulerapi.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.workshop.microphoneschedulerapi.domain.dto.FieldErrorDTO;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ApiError {
    private HttpStatus status;
    private String errorCode;                 // canonical stable id the frontend will use for localisation
    private Map<String, Object> params;       // template params
    private String instance;                  // request path or id
    private String traceId;                   // correlation id for logs/support
    private String developerMessage;          // server-only message (logs)
    private List<FieldErrorDTO> fieldErrors;  // per-field validation errors
}