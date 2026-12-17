package com.thaua.ifrn.chamados.http.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler
    public ResponseEntity<Object> calledNotFoundException(HttpServletRequest request, CalledNotFoundException ex) {
        return this.resolveExceptions(HttpStatus.NOT_FOUND, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> categoryNotFoundException(HttpServletRequest request, CategoryNotFoundException ex) {
        return this.resolveExceptions(HttpStatus.NOT_FOUND, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> sectorNotFoundException(HttpServletRequest request, SectorNotFoundException ex) {
        return this.resolveExceptions(HttpStatus.NOT_FOUND, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> technicalNotFoundException(HttpServletRequest request, TechnicalNotFoundException ex) {
        return this.resolveExceptions(HttpStatus.NOT_FOUND, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> userNotFoundException(HttpServletRequest request, UserNotFoundException ex) {
        return this.resolveExceptions(HttpStatus.NOT_FOUND, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> invalidCalledOperation(HttpServletRequest request, InvalidCalledOperation ex) {
        return this.resolveExceptions(HttpStatus.BAD_REQUEST, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> calledAccessDeniedException(HttpServletRequest request, CalledAccessDeniedException ex) {
        return this.resolveExceptions(HttpStatus.FORBIDDEN, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> accessDeniedException(HttpServletRequest request, AccessDeniedException ex) {
        return this.resolveExceptions(HttpStatus.FORBIDDEN, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> authenticationException(HttpServletRequest request, AuthenticationException ex) {
        return this.resolveExceptions(HttpStatus.UNAUTHORIZED, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> dataIntegrityViolationException(HttpServletRequest request, DataIntegrityViolationException ex) {
        return this.resolveExceptions(HttpStatus.CONFLICT, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> methodArgumentNotValidException(HttpServletRequest request, MethodArgumentNotValidException ex) {
        return this.resolveExceptions(HttpStatus.BAD_REQUEST, request, ex);
    }

    @ExceptionHandler
    public ResponseEntity<Object> responseStatusException(HttpServletRequest request, ResponseStatusException ex) {
        return this.resolveExceptions(HttpStatus.valueOf(ex.getStatusCode().value()), request, ex);
    }

    private ResponseEntity<Object> resolveExceptions(HttpStatus status, HttpServletRequest request, Exception ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("path", request.getRequestURI());

        if (ex instanceof MethodArgumentNotValidException beanValidationEx) {
            Map<String, String> errors = new HashMap<>();
            beanValidationEx.getBindingResult().getFieldErrors().forEach(error
                    -> errors.put(error.getField(), error.getDefaultMessage()));
            body.put("message", errors);
        } else if (ex instanceof AuthenticationException) {
            body.put("message", "Email ou senha inválidos");
        } else if (ex instanceof DataIntegrityViolationException) {
            body.put("message", "Não foi possível salvar ou excluir o registro: existem dados duplicados, inválidos ou vínculos com outros registros");
        } else if (ex instanceof ResponseStatusException responseStatusEx) {
            body.put("message", responseStatusEx.getReason());
        } else {
            body.put("message", ex.getMessage());
        }

        return new ResponseEntity<>(body, status);
    }
}
