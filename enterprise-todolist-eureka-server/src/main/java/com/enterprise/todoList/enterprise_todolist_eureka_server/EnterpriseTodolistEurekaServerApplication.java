package com.enterprise.todoList.enterprise_todolist_eureka_server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@EnableEurekaServer
@SpringBootApplication
public class EnterpriseTodolistEurekaServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(EnterpriseTodolistEurekaServerApplication.class, args);
	}

}
