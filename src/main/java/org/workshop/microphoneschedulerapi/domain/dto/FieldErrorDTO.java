package org.workshop.microphoneschedulerapi.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class FieldErrorDTO {
    private String field;
    private String errorCode;
    private Map<String, Object> params;
}
