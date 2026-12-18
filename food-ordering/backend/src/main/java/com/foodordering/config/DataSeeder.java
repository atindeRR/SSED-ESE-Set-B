package com.foodordering.config;

import com.foodordering.model.MenuItem;
import com.foodordering.repo.MenuItemRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seedMenu(MenuItemRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.saveAll(List.of(
                new MenuItem("Margherita Pizza", "Tomato, mozzarella, fresh basil", "Pizza", new BigDecimal("299.00"), "🍕"),
                new MenuItem("Paneer Tikka Pizza", "Smoky paneer, capsicum, onion", "Pizza", new BigDecimal("349.00"), "🍕"),
                new MenuItem("Veg Burger", "Crispy patty, lettuce, cheese", "Burgers", new BigDecimal("149.00"), "🍔"),
                new MenuItem("Chicken Burger", "Grilled chicken, mayo, pickles", "Burgers", new BigDecimal("199.00"), "🍔"),
                new MenuItem("Paneer Butter Masala", "Creamy tomato gravy with paneer", "Main Course", new BigDecimal("259.00"), "🍛"),
                new MenuItem("Butter Chicken", "Classic tandoori chicken in rich gravy", "Main Course", new BigDecimal("329.00"), "🍗"),
                new MenuItem("Veg Biryani", "Aromatic basmati rice with vegetables", "Main Course", new BigDecimal("229.00"), "🍚"),
                new MenuItem("Masala Dosa", "Crisp dosa with potato filling", "South Indian", new BigDecimal("129.00"), "🥞"),
                new MenuItem("Veg Hakka Noodles", "Wok-tossed noodles with veggies", "Chinese", new BigDecimal("169.00"), "🍜"),
                new MenuItem("Gulab Jamun (2 pcs)", "Warm syrupy milk dumplings", "Desserts", new BigDecimal("79.00"), "🍮"),
                new MenuItem("Chocolate Brownie", "Fudgy brownie with chocolate sauce", "Desserts", new BigDecimal("119.00"), "🍫"),
                new MenuItem("Masala Chai", "Freshly brewed spiced tea", "Beverages", new BigDecimal("39.00"), "☕"),
                new MenuItem("Mango Lassi", "Chilled yoghurt and mango drink", "Beverages", new BigDecimal("89.00"), "🥭")
            ));
        };
    }
}
