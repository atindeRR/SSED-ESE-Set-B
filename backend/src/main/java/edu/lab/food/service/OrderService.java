package edu.lab.food.service;

import edu.lab.food.dto.CreateOrderRequest;
import edu.lab.food.repository.MenuRepository;
import edu.lab.food.repository.OrderRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final MenuRepository menuRepository;
    private final OrderRepository orderRepository;

    public OrderService(MenuRepository menuRepository, OrderRepository orderRepository) {
        this.menuRepository = menuRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Map<String, Object> createOrder(CreateOrderRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        List<ResolvedOrderLine> resolvedLines = new ArrayList<>();
        int totalAmount = 0;

        for (CreateOrderRequest.OrderItemInput itemInput : request.getItems()) {
            if (itemInput == null || itemInput.getId() == null || itemInput.getId() <= 0) {
                throw new IllegalArgumentException("Each order item must specify a valid positive id");
            }

            // Default missing quantity to 1 to remain compatible with the existing Angular payload.
            int quantity = itemInput.getQuantity() == null ? 1 : itemInput.getQuantity();
            if (quantity <= 0) {
                throw new IllegalArgumentException("Item quantity must be at least 1");
            }

            long menuItemId = itemInput.getId();
            Map<String, Object> menuItem = menuRepository.findById(menuItemId)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found for id: " + menuItemId));

            String itemName = (String) menuItem.get("name");
            int unitPrice = ((Number) menuItem.get("price")).intValue();
            int lineTotal = Math.multiplyExact(unitPrice, quantity);

            totalAmount = Math.addExact(totalAmount, lineTotal);
            resolvedLines.add(new ResolvedOrderLine(menuItemId, itemName, quantity, unitPrice, lineTotal));
        }

        String orderCode = generateOrderCode();
        long orderId = orderRepository.insertOrder(orderCode, totalAmount);

        List<Map<String, Object>> responseItems = new ArrayList<>();
        for (ResolvedOrderLine line : resolvedLines) {
            orderRepository.insertOrderItem(
                orderId,
                line.menuItemId(),
                line.itemName(),
                line.quantity(),
                line.unitPrice()
            );

            Map<String, Object> itemMap = new LinkedHashMap<>();
            itemMap.put("id", line.menuItemId());
            itemMap.put("name", line.itemName());
            itemMap.put("price", line.unitPrice());
            itemMap.put("quantity", line.quantity());
            itemMap.put("lineTotal", line.lineTotal());
            responseItems.add(itemMap);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Order placed successfully");
        response.put("orderId", orderCode);
        response.put("items", responseItems);
        response.put("totalAmount", totalAmount);
        return response;
    }

    private String generateOrderCode() {
        return "FOOD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private record ResolvedOrderLine(long menuItemId, String itemName, int quantity, int unitPrice, int lineTotal) {}
}
