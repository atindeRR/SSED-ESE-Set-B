package com.foodordering.controller;

import com.foodordering.model.CustomerOrder;
import com.foodordering.model.MenuItem;
import com.foodordering.model.OrderLine;
import com.foodordering.model.OrderRequest;
import com.foodordering.repo.MenuItemRepository;
import com.foodordering.repo.OrderRepository;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderRepository orders;
    private final MenuItemRepository menu;

    public OrderController(OrderRepository orders, MenuItemRepository menu) {
        this.orders = orders;
        this.menu = menu;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerOrder place(@Valid @RequestBody OrderRequest req) {
        CustomerOrder order = new CustomerOrder();
        order.setCustomerName(req.getCustomerName());
        order.setPhone(req.getPhone());
        order.setAddress(req.getAddress());
        order.setStatus("PLACED");
        order.setCreatedAt(LocalDateTime.now());
        BigDecimal total = BigDecimal.ZERO;
        for (OrderRequest.Line l : req.getItems()) {
            MenuItem m = menu.findById(l.getMenuItemId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown menu item " + l.getMenuItemId()));
            OrderLine line = new OrderLine();
            line.setOrder(order);
            line.setMenuItemId(m.getId());
            line.setItemName(m.getName());
            line.setQuantity(l.getQuantity());
            line.setUnitPrice(m.getPrice());
            order.getItems().add(line);
            total = total.add(m.getPrice().multiply(BigDecimal.valueOf(l.getQuantity())));
        }
        order.setTotal(total);
        return orders.save(order);
    }

    @GetMapping
    public List<CustomerOrder> recent() {
        return orders.findTop20ByOrderByIdDesc();
    }
}
