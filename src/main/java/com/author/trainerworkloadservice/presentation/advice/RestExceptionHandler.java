package com.author.trainerworkloadservice.presentation.advice;

import com.author.trainerworkloadservice.domain.exception.ResourceNotFoundException;
import com.author.trainerworkloadservice.domain.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

import static com.author.trainerworkloadservice.presentation.config.RestTransactionFilter.RESPONSE_MESSAGE;
import static com.author.trainerworkloadservice.presentation.config.RestTransactionFilter.TRANSACTION_ID;

@RestControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(RestExceptionHandler.class);
    private static final String INVALID_BODY = "Request body is missing or contains invalid JSON or field types";
    private static final String INVALID_FIELDS = "Request validation failed";
    private static final String INVALID_PARAMETER_TEMPLATE = "Invalid value for parameter '%s'";
    private static final String FIELD_ERRORS = "errors";
    private static final String UNEXPECTED_ERROR = "An unexpected error occurred";

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Object> resourceNotFound(ResourceNotFoundException exception, WebRequest request) {
        return problem(exception, HttpStatus.NOT_FOUND, exception.getMessage(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(ValidationException.class)
    ResponseEntity<Object> validationFailed(ValidationException exception, WebRequest request) {
        return problem(exception, HttpStatus.BAD_REQUEST, exception.getMessage(), HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Object> parameterTypeMismatch(MethodArgumentTypeMismatchException exception, WebRequest request) {
        String detail = INVALID_PARAMETER_TEMPLATE.formatted(exception.getName());

        return problem(exception, HttpStatus.BAD_REQUEST, detail, HttpHeaders.EMPTY, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpectedFailure(Exception exception, WebRequest request) {
        LOG.error(UNEXPECTED_ERROR, exception);

        return problem(exception, HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_ERROR, HttpHeaders.EMPTY, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        return problem(exception, status, INVALID_BODY, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        List<FieldError> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldError(error.getField(), error.getDefaultMessage()))
                .toList();

        return validationProblem(exception, status, errors, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException exception,
                                                                            HttpHeaders headers,
                                                                            HttpStatusCode status,
                                                                            WebRequest request) {
        List<FieldError> errors = exception.getParameterValidationResults().stream()
                .flatMap(result -> {
                    String parameterName = result.getMethodParameter().getParameterName();

                    return result.getResolvableErrors().stream()
                            .map(error -> new FieldError(parameterName, error.getDefaultMessage()));
                })
                .toList();

        return validationProblem(exception, status, errors, headers, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body,
                                                          HttpHeaders headers,
                                                          HttpStatusCode status,
                                                          WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            String transactionId = MDC.get(TRANSACTION_ID);

            if (transactionId != null) {
                problem.setProperty(TRANSACTION_ID, transactionId);
            }

            request.setAttribute(RESPONSE_MESSAGE, problem.getDetail(), WebRequest.SCOPE_REQUEST);
        }

        return super.createResponseEntity(body, headers, status, request);
    }

    private ResponseEntity<Object> validationProblem(Exception exception,
                                                     HttpStatusCode status,
                                                     List<FieldError> errors,
                                                     HttpHeaders headers,
                                                     WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, INVALID_FIELDS);
        body.setProperty(FIELD_ERRORS, errors);

        return handleExceptionInternal(exception, body, headers, status, request);
    }

    private ResponseEntity<Object> problem(Exception exception,
                                           HttpStatusCode status,
                                           String detail,
                                           HttpHeaders headers,
                                           WebRequest request) {
        return handleExceptionInternal(
                exception,
                ProblemDetail.forStatusAndDetail(status, detail),
                headers,
                status,
                request
        );
    }

    private record FieldError(String field, String message) {
    }
}
