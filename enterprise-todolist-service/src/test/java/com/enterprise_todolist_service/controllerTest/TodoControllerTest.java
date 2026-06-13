package com.enterprise_todolist_service.controllerTest;

import com.enterprise.todoList.enterprise_todolist_service.controller.TodoController;
import com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto;
import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import com.enterprise.todoList.enterprise_todolist_service.service.TodoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TodoControllerTest {

    @Mock
    private TodoService todoService;

    @InjectMocks
    private TodoController todoController;

    private Todo sampleTodo() {
        return Todo.builder()
                .taskName("Controller Task")
                .taskDescription("desc")
                .taskStartDate(LocalDate.now())
                .taskEndDate(LocalDate.now().plusDays(1))
                .status("PENDING")
                .totalEffortRequired(5)
                .build();
    }

    @Test
    void addTaskDelegatesToService() {
        Todo t = sampleTodo();
        when(todoService.addTask(t)).thenReturn(t);

        Todo result = todoController.addTask(t);

        assertNotNull(result);
        assertEquals("Controller Task", result.getTaskName());
    }

    @Test
    void getAllTodosDelegatesToService() {
        Todo t = sampleTodo();
        Page<Todo> page = new PageImpl<>(List.of(t));
        when(todoService.getAllTasks(0, 5)).thenReturn(page);

        Page<Todo> result = todoController.getAllTodos(0,5);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
    }

    @Test
    void getTodoByIdDelegatesToService() {
        Todo t = sampleTodo();
        when(todoService.getTask("X")).thenReturn(List.of(t));

        List<Todo> result = todoController.getTodoById("X");

        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void updateTaskDelegatesToService() {
        Todo t = sampleTodo();
        when(todoService.updateTask("X")).thenReturn(t);

        Todo result = todoController.updateTask("X");

        assertNotNull(result);
        assertEquals("Controller Task", result.getTaskName());
    }

    @Test
    void getTaskSummaryDelegatesToService() {
        TodoDto dto = TodoDto.builder().taskName("dto").taskDescription("d").taskStatus("S").totalEffortsRequired(1).build();
        when(todoService.getTaskSummary("S")).thenReturn(dto);

        TodoDto result = todoController.getTaskSummary("S");

        assertNotNull(result);
        assertEquals("dto", result.getTaskName());
    }
}

