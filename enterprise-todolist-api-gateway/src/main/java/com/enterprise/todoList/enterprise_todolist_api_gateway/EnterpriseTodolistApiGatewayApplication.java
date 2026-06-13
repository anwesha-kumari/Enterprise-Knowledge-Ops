package com.enterprise.todoList.enterprise_todolist_api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class EnterpriseTodolistApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(EnterpriseTodolistApiGatewayApplication.class, args);
	}

}
