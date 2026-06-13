package com.enterprise.todoList.enterprise_todolist_service.service;

import com.enterprise.todoList.enterprise_todolist_service.dto.TodoDto;
import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import org.springframework.data.domain.Page;

import java.util.List;

public interface TodoService {

    Todo addTask(Todo todo);
    Page<Todo> getAllTasks(int page, int size);
    List<Todo> getTask(String taskName);
    Todo updateTask(String taskName);
    public TodoDto getTaskSummary(String TaskName);

}
