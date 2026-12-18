package com.foodordering.controller;

import com.foodordering.model.MenuItem;
import com.foodordering.repo.MenuItemRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu")
public class MenuController {
    private final MenuItemRepository repo;

    public MenuController(MenuItemRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<MenuItem> menu() {
        return repo.findAll();
    }
}
