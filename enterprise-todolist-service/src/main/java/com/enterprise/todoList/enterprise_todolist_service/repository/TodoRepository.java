package com.enterprise.todoList.enterprise_todolist_service.repository;

import com.enterprise.todoList.enterprise_todolist_service.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    List<Todo> findByTaskName(String taskName);
}
