package com.vsas.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    @Test
    void handleValidation_buildsBodyWithErrors() {
        var target = new Object();
        var binding = new BeanPropertyBindingResult(target, "target");
        binding.addError(new FieldError("target", "username", "must not be blank"));
        var ex = new MethodArgumentNotValidException(null, binding);

        GlobalExceptionHandler geh = new GlobalExceptionHandler();
        ResponseEntity<Map<String, Object>> resp = geh.handleValidation(ex);
        assertEquals(400, resp.getStatusCode().value());
        assertTrue(resp.getBody().get("message").toString().contains("Validation failed"));
        assertTrue(resp.getBody().toString().contains("username"));
    }

    @Test
    void handleExists_returnsConflictWithMessage() {
        GlobalExceptionHandler geh = new GlobalExceptionHandler();
        ResponseEntity<Map<String,Object>> resp = geh.handleExists(new UserAlreadyExistsException("dup"));
        assertEquals(409, resp.getStatusCode().value());
        assertTrue(resp.getBody().get("message").toString().contains("dup"));
    }
}

