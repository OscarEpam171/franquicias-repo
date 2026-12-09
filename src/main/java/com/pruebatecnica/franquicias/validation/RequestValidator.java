package com.pruebatecnica.franquicias.validation;

import com.pruebatecnica.franquicias.exception.RequestValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Comparator;
import java.util.Set;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Los endpoints funcionales de WebFlux no disparan automaticamente las
 * anotaciones {@code jakarta.validation} como lo hace {@code @Valid} en un
 * {@code @RestController}, asi que la validacion se ejecuta explicitamente
 * aqui y cualquier violacion se traduce a un {@link RequestValidationException}
 * (400) manejado por el handler de errores global.
 */
@Component
public class RequestValidator {

    private final Validator validator;

    public RequestValidator(Validator validator) {
        this.validator = validator;
    }

    public <T> Mono<T> validate(T target) {
        Set<ConstraintViolation<T>> violations = validator.validate(target);
        if (violations.isEmpty()) {
            return Mono.just(target);
        }
        var messages = violations.stream()
                .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                .map(v -> "%s: %s".formatted(v.getPropertyPath(), v.getMessage()))
                .toList();
        return Mono.error(new RequestValidationException(messages));
    }
}
