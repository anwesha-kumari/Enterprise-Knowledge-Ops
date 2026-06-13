package com.enterprise_todolist_service.entityTest;

import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class TodoEntityTest {

    @Test
    void builderAndSettersWork() {
        Todo t = Todo.builder()
                .taskName("n")
                .taskDescription("d")
                .taskStartDate(LocalDate.now())
                .taskEndDate(LocalDate.now().plusDays(1))
                .status("S")
                .totalEffortRequired(2)
                .build();

        assertEquals("n", t.getTaskName());
        assertEquals("d", t.getTaskDescription());
        assertEquals("S", t.getStatus());

        t.setTaskName("x");
        assertEquals("x", t.getTaskName());
    }
}

