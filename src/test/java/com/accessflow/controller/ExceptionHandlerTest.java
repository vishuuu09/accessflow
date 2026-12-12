package com.accessflow.controller;

import com.accessflow.exception.CardAlreadyAssignedException;
import com.accessflow.exception.CardNotFoundException;
import com.accessflow.exception.DuplicateEmailException;
import com.accessflow.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.*;

public class ExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    public void testHandleValidationExceptions() {
        BindException bindException = new BindException(new Object(), "test");
        bindException.addError(new FieldError("test", "email", "must be a valid email"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindException.getBindingResult());

        var response = handler.handleValidationExceptions(ex);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("email"));
        assertEquals("must be a valid email", response.getBody().get("email"));
    }

    @Test
    public void testHandleHttpMessageNotReadable() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("JSON parse error");

        var response = handler.handleHttpMessageNotReadable(ex);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Malformed request body", response.getBody().get("message"));
    }

    @Test
    public void testHandleMethodArgumentTypeMismatch() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", null, null);

        var response = handler.handleMethodArgumentTypeMismatch(ex);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Invalid parameter value", response.getBody().get("message"));
    }

    @Test
    public void testHandleMissingParameter() {
        MissingServletRequestParameterException ex = new MissingServletRequestParameterException(
                "startTime", "LocalDateTime");

        var response = handler.handleMissingParameter(ex);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Missing request parameter", response.getBody().get("message"));
    }

    @Test
    public void testHandleServletRequestBindingException() {
        ServletRequestBindingException ex = new ServletRequestBindingException("Binding error");

        var response = handler.handleMissingParameter(ex);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Missing request parameter", response.getBody().get("message"));
    }

    @Test
    public void testHandleCardNotFound() {
        CardNotFoundException ex = new CardNotFoundException("Card not found with ID: 999");

        var response = handler.handleCardNotFound(ex);

        assertEquals(404, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Card not found with ID: 999", response.getBody().get("message"));
    }

    @Test
    public void testHandleCardAlreadyAssigned() {
        CardAlreadyAssignedException ex = new CardAlreadyAssignedException("Card UID 'TEST123' is already registered");

        var response = handler.handleCardAlreadyAssigned(ex);

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Card UID 'TEST123' is already registered", response.getBody().get("message"));
    }

    @Test
    public void testHandleDuplicateEmail() {
        DuplicateEmailException ex = new DuplicateEmailException("Email already exists");

        var response = handler.handleDuplicateEmail(ex);

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Email already exists", response.getBody().get("message"));
    }

    @Test
    public void testHandleDataIntegrityViolation() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Unique constraint violation on card_uid");

        var response = handler.handleDataIntegrityViolation(ex);

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Database constraint violation", response.getBody().get("message"));
    }

    @Test
    public void testHandleUnexpectedException() {
        RuntimeException ex = new RuntimeException("Internal database connection failed: password=secret123");

        var response = handler.handleException(ex);

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("Internal server error", response.getBody().get("message"));

        String message = response.getBody().get("message");
        assertFalse(message.contains("password"));
        assertFalse(message.contains("secret123"));
        assertFalse(message.contains("database connection"));
        assertFalse(message.contains("stack trace"));
    }

    @Test
    public void testHandleAccessDenied() {
        AccessDeniedException ex = new AccessDeniedException("Access denied");

        assertThrows(AccessDeniedException.class, () -> handler.handleAccessDenied(ex));
    }
}