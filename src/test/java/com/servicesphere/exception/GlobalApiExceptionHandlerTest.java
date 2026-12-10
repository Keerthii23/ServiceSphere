package com.servicesphere.exception;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@org.junit.jupiter.api.extension.ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class GlobalApiExceptionHandlerTest {
    private final GlobalApiExceptionHandler handler = new GlobalApiExceptionHandler();

    @Test
    void returnsStableFieldLevelValidationErrors() {
        BindingResult bindingResult = mock(BindingResult.class);
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("request", "name", "Name is required"),
                new FieldError("request", "phone", "Phone is invalid")));

        var response = handler.handleValidation(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Request validation failed.", response.getBody().message());
        assertEquals("Name is required", response.getBody().fieldErrors().get("name"));
        assertEquals("Phone is invalid", response.getBody().fieldErrors().get("phone"));
    }

    @Test
    void returnsSafeMessageForMalformedRequests() {
        var response = handler.handleUnreadableRequest(
                mock(org.springframework.http.converter.HttpMessageNotReadableException.class));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Request contains an invalid value or malformed JSON.", response.getBody().message());
        assertTrue(response.getBody().fieldErrors().isEmpty());
    }
}
