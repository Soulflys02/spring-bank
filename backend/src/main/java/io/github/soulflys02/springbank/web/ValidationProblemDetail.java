package io.github.soulflys02.springbank.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import org.springframework.http.ProblemDetail;

/** A 400 problem that also says what is wrong with each invalid field. */
public class ValidationProblemDetail extends ProblemDetail {
    private final Map<String, String> errors;

    ValidationProblemDetail(ProblemDetail problem, Map<String, String> errors) {
        super(problem);
        this.errors = errors;
    }

    @Schema(description = "The message of each invalid field, by field name")
    public Map<String, String> getErrors() {
        return errors;
    }
}
