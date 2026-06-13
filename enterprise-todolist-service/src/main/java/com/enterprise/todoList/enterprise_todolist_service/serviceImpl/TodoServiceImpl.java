package com.enterprise.todoList.enterprise_todolist_service.serviceImpl;

import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import com.enterprise.todoList.enterprise_todolist_service.exception.ResourceNotFoundException;
import com.enterprise.todoList.enterprise_todolist_service.repository.TodoRepository;
import com.enterprise.todoList.enterprise_todolist_service.service.TodoService;
import com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TodoServiceImpl implements TodoService {

    private final TodoRepository todoRepository;

    @Override
    public Todo addTask(Todo task) {
        if(task.getTotalEffortRequired()<= 0){
            throw new RuntimeException("Effort should be greater than 0");
        }

       if(task.getTaskEndDate().isBefore(task.getTaskStartDate())){
           throw new RuntimeException("End date cannot be before start date");
       }
       log.info("Task added Successfully");
       return todoRepository.save(task);
    }

    @Override
    public Page<Todo> getAllTasks(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("taskStartDate").descending());
        return todoRepository.findAll(pageable);
    }

    @Override
    public List<Todo> getTask(String taskName) {
        return todoRepository.findByTaskName(taskName);
    }

    @Override
    @CircuitBreaker(name = "todoService", fallbackMethod = "fallBackMethod")
    public Todo updateTask(String taskName) {
        if(taskName.equals("fails"))
        {
            throw new RuntimeException("Simulated service failure");
        }
        List<Todo> tasks = todoRepository.findByTaskName(taskName);

        if(tasks.isEmpty())
        {
            throw new ResourceNotFoundException("task not found");
        }

        Todo task = tasks.get(0);
        if(task.getTaskEndDate().isBefore(LocalDate.now())){
            task.setStatus("PENDING");
        }
        else {
            task.setStatus("COMPLETED");
        }
        return todoRepository.save(task);
    }

    public Todo fallbackMethod(String taskName, Throwable ex)
    {
        return Todo.builder().taskName("Fallback Task").taskDescription("This is a fallback task due to service failure").status("SERVICE_UNAVAILABLE").totalEffortRequired(0).build();
    }

    public TodoDto getTaskSummary(String TaskName)
    {
        List<Todo> tasks = todoRepository.findByTaskName(TaskName);
        if(tasks.isEmpty())
        {
            throw new ResourceNotFoundException("task not found");
        }
        Todo task = tasks.get(0);
        return TodoDto.builder()
                .taskName(task.getTaskName())
                .taskDescription(task.getTaskDescription())
                .taskStatus(task.getStatus())
                .totalEffortsRequired(task.getTotalEffortRequired())
                .build();
    }
}
