package com.enterprise.todoList.enterprise_todolist_service.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "todos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Todo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Task name is required")
    private String taskName;

    @NotBlank(message = "Description Required")
    private String taskDescription;

    @NotNull(message = "Start date required")
    private LocalDate taskStartDate;

    @NotNull(message = "End date required")
    private LocalDate taskEndDate;

    @NotBlank(message = "Status is required")
    private String status;

    @Min(value = 1, message = "Effort should be greater than 0")
    private Integer totalEffortRequired;
}