package com.enterprise_todolist_service.serviceImplTest;

import com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto;
import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import com.enterprise.todoList.enterprise_todolist_service.exception.ResourceNotFoundException;
import com.enterprise.todoList.enterprise_todolist_service.repository.TodoRepository;
import com.enterprise.todoList.enterprise_todolist_service.serviceImpl.TodoServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TodoServiceImplTest {

    @Mock
    private TodoRepository todoRepository;

    @InjectMocks
    private TodoServiceImpl todoService;

    private Todo sampleTodo() {
        return Todo.builder()
                .taskName("Test Task")
                .taskDescription("Test Description")
                .taskStartDate(LocalDate.now())
                .taskEndDate(LocalDate.now().plusDays(1))
                .status("PENDING")
                .totalEffortRequired(10)
                .build();
    }

    @Test
    void addTaskSuccessTest() {
        Todo todo = sampleTodo();
        when(todoRepository.save(todo)).thenReturn(todo);

        Todo savedTodo = todoService.addTask(todo);

        assertNotNull(savedTodo);
        assertEquals("Test Task", savedTodo.getTaskName());
        verify(todoRepository, times(1)).save(todo);
    }

    @Test
    void addTaskFailureEffortTest() {
        Todo todo = sampleTodo();
        todo.setTotalEffortRequired(0);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> todoService.addTask(todo));
        assertEquals("Effort should be greater than 0", exception.getMessage());
        verify(todoRepository, never()).save(any());
    }

    @Test
    void addTaskInvalidDateTest() {
        Todo todo = sampleTodo();
        todo.setTaskEndDate(LocalDate.now().minusDays(1));
        RuntimeException exception = assertThrows(RuntimeException.class, () -> todoService.addTask(todo));
        assertEquals("End date cannot be before start date", exception.getMessage());
        verify(todoRepository, never()).save(any());
    }

    @Test
    void getTaskTest() {
        Todo todo = Todo.builder().taskName("Spring Boot").build();
        when(todoRepository.findByTaskName("Spring Boot")).thenReturn(List.of(todo));

        List<Todo> todoList = todoService.getTask("Spring Boot");
        assertEquals(1, todoList.size());
        assertEquals("Spring Boot", todoList.get(0).getTaskName());
        verify(todoRepository, times(1)).findByTaskName("Spring Boot");
    }

    @Test
    void getAllTasksReturnsPage() {
        Todo t1 = sampleTodo();
        Todo t2 = sampleTodo();
        List<Todo> content = List.of(t1, t2);
        Page<Todo> page = new PageImpl<>(content);

        when(todoRepository.findAll(any(Pageable.class))).thenReturn(page);

        Page<Todo> result = todoService.getAllTasks(0, 2);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        ArgumentCaptor<Pageable> pc = ArgumentCaptor.forClass(Pageable.class);
        verify(todoRepository).findAll(pc.capture());
        Pageable used = pc.getValue();
        assertEquals(0, used.getPageNumber());
        assertEquals(2, used.getPageSize());
    }

    @Test
    void getAllTasksEmptyPage() {
        Page<Todo> page = Page.empty();
        when(todoRepository.findAll(any(Pageable.class))).thenReturn(page);

        Page<Todo> result = todoService.getAllTasks(1, 5);

        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
        verify(todoRepository, times(1)).findAll(any(Pageable.class));
    }

    @Test
    void updateTaskSuccessSetsCompletedWhenEndDateAfterNow() {
        Todo todo = sampleTodo();
        todo.setTaskEndDate(LocalDate.now().plusDays(5));
        when(todoRepository.findByTaskName("Task"))
                .thenReturn(List.of(todo));
        when(todoRepository.save(any(Todo.class))).thenAnswer(i -> i.getArgument(0));

        Todo updated = todoService.updateTask("Task");

        assertNotNull(updated);
        assertEquals("COMPLETED", updated.getStatus());
        verify(todoRepository).findByTaskName("Task");
        verify(todoRepository).save(any(Todo.class));
    }

    @Test
    void updateTaskSuccessSetsPendingWhenEndDateBeforeNow() {
        Todo todo = sampleTodo();
        todo.setTaskEndDate(LocalDate.now().minusDays(1));
        when(todoRepository.findByTaskName("Task"))
                .thenReturn(List.of(todo));
        when(todoRepository.save(any(Todo.class))).thenAnswer(i -> i.getArgument(0));

        Todo updated = todoService.updateTask("Task");

        assertNotNull(updated);
        assertEquals("PENDING", updated.getStatus());
        verify(todoRepository).findByTaskName("Task");
        verify(todoRepository).save(any(Todo.class));
    }

    @Test
    void updateTaskFailsWithSimulatedFailure() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> todoService.updateTask("fails"));
        assertEquals("Simulated service failure", ex.getMessage());
    }

    @Test
    void updateTaskNotFoundThrowsResourceNotFound() {
        when(todoRepository.findByTaskName("Missing"))
                .thenReturn(new ArrayList<>());

        assertThrows(ResourceNotFoundException.class, () -> todoService.updateTask("Missing"));
        verify(todoRepository).findByTaskName("Missing");
    }

    @Test
    void fallbackMethodReturnsFallbackTodo() {
        Todo fallback = todoService.fallbackMethod("java", new RuntimeException("Service Down"));
        assertNotNull(fallback);
        assertEquals("Fallback Task", fallback.getTaskName());
        assertEquals("SERVICE_UNAVAILABLE", fallback.getStatus());
        assertEquals(0, fallback.getTotalEffortRequired());
    }

    @Test
    void getTaskSummaryReturnsDtoWhenFound() {
        Todo todo = sampleTodo();
        todo.setTaskName("SummaryTask");
        when(todoRepository.findByTaskName("SummaryTask")).thenReturn(List.of(todo));

        TodoDto dto = todoService.getTaskSummary("SummaryTask");

        assertNotNull(dto);
        assertEquals("SummaryTask", dto.getTaskName());
        assertEquals(todo.getTaskDescription(), dto.getTaskDescription());
        assertEquals(todo.getStatus(), dto.getTaskStatus());
        assertEquals(todo.getTotalEffortRequired(), dto.getTotalEffortsRequired());

        verify(todoRepository).findByTaskName("SummaryTask");
    }

    @Test
    void getTaskSummaryNotFoundThrows() {
        when(todoRepository.findByTaskName("X"))
                .thenReturn(new ArrayList<>());

        assertThrows(ResourceNotFoundException.class, () -> todoService.getTaskSummary("X"));
        verify(todoRepository).findByTaskName("X");
    }

}
