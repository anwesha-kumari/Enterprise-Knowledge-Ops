package com.enterprise_todolist_service.exceptionTest;

import com.enterprise.todoList.enterprise_todolist_service.exception.GlobalExceptionHandler;
import com.enterprise.todoList.enterprise_todolist_service.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

public class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleResourceNotFoundReturnsNotFound() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Not Found");
        ResponseEntity<String> resp = handler.handleResourceNotFoundException(ex);

        assertNotNull(resp);
        assertEquals(404, resp.getStatusCode().value());
        assertEquals("Not Found", resp.getBody());
    }
}
