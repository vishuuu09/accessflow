package com.accessflow.controller;

import com.accessflow.dto.ApiErrorResponse;
import com.accessflow.exception.CardAlreadyAssignedException;
import com.accessflow.exception.CardNotFoundException;
import com.accessflow.exception.DuplicateEmailException;
import com.accessflow.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private HttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");
        return request;
    }

    @Test
    void testHandleValidationExceptions() {
        BindException bindException = new BindException(new Object(), "test");
        bindException.addError(
                new FieldError("test", "email", "must be a valid email")
        );

        MethodArgumentNotValidException ex =
                new MethodArgumentNotValidException(null, bindException.getBindingResult());

        var response = handler.handleValidationExceptions(ex, request());

        assertEquals(400, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("Validation failed", body.getMessage());
        assertEquals("Bad Request", body.getError());
        assertEquals("/api/test", body.getPath());
        assertNotNull(body.getTimestamp());
        assertEquals("must be a valid email", body.getFieldErrors().get("email"));
    }

    @Test
    void testHandleHttpMessageNotReadable() {
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("JSON parse error");

        var response = handler.handleHttpMessageNotReadable(ex, request());

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Malformed request body", response.getBody().getMessage());
    }

    @Test
    void testHandleMethodArgumentTypeMismatch() {
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException(
                        "abc", Long.class, "id", null, null
                );

        var response = handler.handleMethodArgumentTypeMismatch(ex, request());

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Invalid parameter value", response.getBody().getMessage());
    }

    @Test
    void testHandleMissingParameter() {
        MissingServletRequestParameterException ex =
                new MissingServletRequestParameterException(
                        "startTime", "LocalDateTime"
                );

        var response = handler.handleMissingParameter(ex, request());

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Missing request parameter", response.getBody().getMessage());
    }

    @Test
    void testHandleServletRequestBindingException() {
        ServletRequestBindingException ex =
                new ServletRequestBindingException("Binding error");

        var response = handler.handleMissingParameter(ex, request());

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Missing request parameter", response.getBody().getMessage());
    }

    @Test
    void testHandleCardNotFound() {
        CardNotFoundException ex =
                new CardNotFoundException("Card not found with ID: 999");

        var response = handler.handleCardNotFound(ex, request());

        assertEquals(404, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Card not found with ID: 999", response.getBody().getMessage());
    }

    @Test
    void testHandleCardAlreadyAssigned() {
        CardAlreadyAssignedException ex =
                new CardAlreadyAssignedException(
                        "Card UID 'TEST123' is already registered"
                );

        var response = handler.handleCardAlreadyAssigned(ex, request());

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(
                "Card UID 'TEST123' is already registered",
                response.getBody().getMessage()
        );
    }

    @Test
    void testHandleDuplicateEmail() {
        DuplicateEmailException ex =
                new DuplicateEmailException("Email already exists");

        var response = handler.handleDuplicateEmail(ex, request());

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Email already exists", response.getBody().getMessage());
    }

    @Test
    void testHandleDataIntegrityViolation() {
        DataIntegrityViolationException ex =
                new DataIntegrityViolationException(
                        "Unique constraint violation on card_uid"
                );

        var response = handler.handleDataIntegrityViolation(ex, request());

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(
                "Database constraint violation",
                response.getBody().getMessage()
        );
    }

    @Test
    void testHandleUnexpectedException() {
        RuntimeException ex = new RuntimeException(
                "Internal database connection failed: password=secret123"
        );

        var response = handler.handleException(ex, request());

        assertEquals(500, response.getStatusCode().value());

        ApiErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("Internal server error", body.getMessage());
        assertEquals(500, body.getStatus());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(), body.getError());

        String message = body.getMessage();
        assertFalse(message.contains("password"));
        assertFalse(message.contains("secret123"));
        assertFalse(message.contains("database connection"));
        assertFalse(message.contains("stack trace"));
    }

    @Test
    void testHandleAccessDenied() {
        AccessDeniedException ex = new AccessDeniedException("Access denied");

        assertThrows(
                AccessDeniedException.class,
                () -> handler.handleAccessDenied(ex)
        );
    }
}
