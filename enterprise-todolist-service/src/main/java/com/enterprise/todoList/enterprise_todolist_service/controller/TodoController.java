package com.enterprise.todoList.enterprise_todolist_service.controller;


import com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto;
import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import com.enterprise.todoList.enterprise_todolist_service.service.TodoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/todolist/api/v1/user")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @PostMapping("/add-list")
    public Todo addTask(@Valid @RequestBody Todo task) {
        return todoService.addTask(task);
    }

    @GetMapping("/list/all")
    public Page<Todo> getAllTodos(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "5") int size) {
        return todoService.getAllTasks(page, size);
    }
    @GetMapping("/list/{taskName}")
    public List<Todo> getTodoById(@PathVariable String taskName)
    {
        return todoService.getTask(taskName);
    }

    @PutMapping("/update/{taskName}")
    public Todo updateTask(@PathVariable String taskName)
    {
        return todoService.updateTask(taskName);
    }

    @GetMapping("/summary/{taskName}")
    public TodoDto getTaskSummary(@PathVariable String taskName) {
        return todoService.getTaskSummary(taskName);
    }


}