package com.enterprise_todolist_service.modelTest;

import com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TodoDtoTest {

    @Test
    void builderAndGettersWork() {
        TodoDto dto = TodoDto.builder().taskName("n").taskDescription("d").taskStatus("S").totalEffortsRequired(3).build();
        assertEquals("n", dto.getTaskName());
        assertEquals("d", dto.getTaskDescription());
        assertEquals("S", dto.getTaskStatus());
        assertEquals(3, dto.getTotalEffortsRequired());
    }
}

