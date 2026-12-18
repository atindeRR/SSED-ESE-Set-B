package edu.lab.food;

import edu.lab.food.service.MenuService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class FoodApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FoodApiApplication.class, args);
    }

    @Bean
    ApplicationRunner seedDefaultMenu(MenuService menuService) {
        return args -> menuService.seedDefaultMenu();
    }
}
