package edu.lab.food.service;

import edu.lab.food.repository.MenuRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuService {

    private static final List<SeedMenuItem> DEFAULT_MENU = List.of(
        new SeedMenuItem(1L, "Margherita Pizza", 249),
        new SeedMenuItem(2L, "Veg Burger", 129),
        new SeedMenuItem(3L, "Pasta Alfredo", 199)
    );

    private final MenuRepository menuRepository;

    public MenuService(MenuRepository menuRepository) {
        this.menuRepository = menuRepository;
    }

    public List<Map<String, Object>> getMenu() {
        return menuRepository.findAll();
    }

    @Transactional
    public void seedDefaultMenu() {
        for (SeedMenuItem item : DEFAULT_MENU) {
            if (!menuRepository.existsById(item.id())) {
                menuRepository.insertSeedItem(item.id(), item.name(), item.price());
            }
        }
    }

    private record SeedMenuItem(long id, String name, int price) {}
}
