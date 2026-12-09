package com.pruebatecnica.franquicias.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pruebatecnica.franquicias.dto.response.ErrorResponse;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.core.codec.DecodingException;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

/**
 * Manejador global de errores para los endpoints funcionales. A diferencia
 * de un stack con {@code @RestController}, los endpoints de tipo
 * {@code RouterFunction}/{@code HandlerFunction} no son interceptados por
 * {@code @ExceptionHandler}/{@code @ControllerAdvice}, por lo que el
 * mecanismo soportado por Spring WebFlux es registrar un
 * {@link WebExceptionHandler} con prioridad mayor a la de los manejadores
 * por defecto (de ahi el {@code @Order(-2)}, un valor menor a los -1 que usa
 * Spring internamente).
 */
@Component
@Order(-2)
public class GlobalErrorWebExceptionHandler implements WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalErrorWebExceptionHandler.class);

    private final ObjectMapper objectMapper;

    public GlobalErrorWebExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus status;
        String message;
        List<String> details = List.of();

        if (ex instanceof RequestValidationException validationException) {
            status = validationException.getStatus();
            message = validationException.getMessage();
            details = validationException.getErrors();
        } else if (ex instanceof ApiException apiException) {
            status = apiException.getStatus();
            message = apiException.getMessage();
        } else if (ex instanceof ServerWebInputException || ex instanceof DecodingException) {
            status = HttpStatus.BAD_REQUEST;
            message = "El cuerpo de la solicitud es invalido o no se pudo interpretar";
        } else if (ex instanceof ErrorResponseException errorResponseException) {
            // Cubre los errores que WebFlux genera internamente cuando ninguna
            // RouterFunction coincide con la peticion (ruta inexistente, verbo
            // HTTP no soportado, Content-Type no aceptado, etc.): sin esta rama,
            // trafico de cliente perfectamente normal (un typo de URL, un verbo
            // equivocado) se reportaria como 500 en vez de respetar el status
            // real (404/405/415) que la propia excepcion ya trae.
            status = HttpStatus.valueOf(errorResponseException.getStatusCode().value());
            String detail = errorResponseException.getBody().getDetail();
            message = detail != null ? detail : status.getReasonPhrase();
        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            message = "Ocurrio un error inesperado";
            log.error("Error no controlado atendiendo {} {}", exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath(), ex);
        }

        ErrorResponse errorResponse = new ErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message, details,
                exchange.getRequest().getPath().value());

        return writeResponse(exchange, status, errorResponse);
    }

    private Mono<Void> writeResponse(ServerWebExchange exchange, HttpStatus status, ErrorResponse errorResponse) {
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(errorResponse);
        } catch (Exception serializationError) {
            log.error("No se pudo serializar la respuesta de error", serializationError);
            exchange.getResponse().setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
            return exchange.getResponse().setComplete();
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
