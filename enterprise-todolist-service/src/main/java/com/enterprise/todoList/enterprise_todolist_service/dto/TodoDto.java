package com.enterprise.todoList.enterprise_todolist_service.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TodoDto {

    private String taskName;
    private String taskDescription;
    private String taskStatus;
    private Integer totalEffortsRequired;
}
