package com.tokiomarine.transfers.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.tokiomarine.transfers.domain.InvalidTransferException;
import com.tokiomarine.transfers.domain.NoApplicableFeeException;

/** Todo erro sai como {@link ApiError}, inclusive os do próprio Spring MVC (405, 415...). */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_DATA = "Dados inválidos.";
    private static final String INVALID_FORMAT = "formato inválido";

    @ExceptionHandler({NoApplicableFeeException.class, InvalidTransferException.class})
    public ResponseEntity<ApiError> businessRule(RuntimeException ex) {
        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;
        return ResponseEntity.status(status).body(new ApiError(status.value(), ex.getMessage()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> invalidParameter(ConstraintViolationException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            // o caminho vem como "metodo.parametro"
            String path = violation.getPropertyPath().toString();
            fields.putIfAbsent(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
        }
        return ResponseEntity.badRequest().body(invalidData(fields));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> malformedParameter(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(invalidData(Map.of(ex.getName(), INVALID_FORMAT)));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatus status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return handleExceptionInternal(ex, invalidData(fields), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex,
            HttpHeaders headers, HttpStatus status, WebRequest request) {
        ApiError error = invalidData(Map.of(ex.getParameterName(), "é obrigatório"));
        return handleExceptionInternal(ex, error, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatus status, WebRequest request) {
        return handleExceptionInternal(ex, invalidData(malformedField(ex)), headers, status, request);
    }

    /** Ponto único por onde passam os erros do Spring MVC. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatus status, WebRequest request) {
        Object error = body != null ? body : new ApiError(status.value(), messageFor(status));
        return super.handleExceptionInternal(ex, error, headers, status, request);
    }

    private static Map<String, String> malformedField(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JsonMappingException) {
            List<JsonMappingException.Reference> path = ((JsonMappingException) ex.getCause()).getPath();
            if (!path.isEmpty() && path.get(0).getFieldName() != null) {
                return Map.of(path.get(0).getFieldName(), INVALID_FORMAT);
            }
        }
        return Map.of();
    }

    private static ApiError invalidData(Map<String, String> fields) {
        return new ApiError(HttpStatus.BAD_REQUEST.value(), INVALID_DATA, fields);
    }

    private static String messageFor(HttpStatus status) {
        switch (status) {
            case METHOD_NOT_ALLOWED:
                return "Método não permitido para este endereço.";
            case UNSUPPORTED_MEDIA_TYPE:
                return "Envie o corpo em JSON (Content-Type: application/json).";
            default:
                return status.is5xxServerError() ? "Erro interno." : "Requisição inválida.";
        }
    }
}
