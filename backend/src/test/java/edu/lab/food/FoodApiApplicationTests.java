package edu.lab.food;

import static org.assertj.core.api.Assertions.assertThat;

import edu.lab.food.repository.OrderRepository;
import edu.lab.food.service.MenuService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FoodApiApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private MenuService menuService;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void getMenuReturnsSeededMenuAndSeedingIsIdempotent() {
        menuService.seedDefaultMenu();

        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
            "/api/menu",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(3);
        assertThat(response.getBody().get(0))
            .containsEntry("name", "Margherita Pizza")
            .containsEntry("price", 249);
    }

    @Test
    void postOrdersCreatesAndPersistsValidOrder() {
        Map<String, Object> payload = Map.of(
            "items",
            List.of(Map.of("id", 1, "quantity", 2))
        );

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
            "/api/orders",
            HttpMethod.POST,
            new HttpEntity<>(payload),
            new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("message")).isEqualTo("Order placed successfully");
        assertThat((String) body.get("orderId")).startsWith("FOOD-");
        assertThat(body.get("totalAmount")).isEqualTo(498);

        String orderCode = (String) body.get("orderId");
        Map<String, Object> persistedOrder = orderRepository.findOrderByCode(orderCode).orElseThrow();
        assertThat(persistedOrder.get("totalAmount")).isEqualTo(498);

        long dbOrderId = ((Number) persistedOrder.get("id")).longValue();
        List<Map<String, Object>> persistedItems = orderRepository.findOrderItems(dbOrderId);
        assertThat(persistedItems).hasSize(1);
        assertThat(persistedItems.get(0))
            .containsEntry("itemName", "Margherita Pizza")
            .containsEntry("quantity", 2)
            .containsEntry("unitPrice", 249);
    }

    @Test
    void postOrdersSupportsAngularPayloadAndUsesAuthoritativeDatabasePrice() {
        Map<String, Object> payload = Map.of(
            "items",
            List.of(Map.of("id", 2, "name", "Veg Burger", "price", 1))
        );

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
            "/api/orders",
            HttpMethod.POST,
            new HttpEntity<>(payload),
            new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("totalAmount")).isEqualTo(129);
    }

    @Test
    void postOrdersRejectsEmptyUnknownAndInvalidQuantityOrders() {
        ResponseEntity<Map<String, Object>> emptyOrder = restTemplate.exchange(
            "/api/orders",
            HttpMethod.POST,
            new HttpEntity<>(Map.of("items", List.of())),
            new ParameterizedTypeReference<>() {}
        );
        assertThat(emptyOrder.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<Map<String, Object>> unknownItem = restTemplate.exchange(
            "/api/orders",
            HttpMethod.POST,
            new HttpEntity<>(Map.of("items", List.of(Map.of("id", 999, "quantity", 1)))),
            new ParameterizedTypeReference<>() {}
        );
        assertThat(unknownItem.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<Map<String, Object>> zeroQty = restTemplate.exchange(
            "/api/orders",
            HttpMethod.POST,
            new HttpEntity<>(Map.of("items", List.of(Map.of("id", 1, "quantity", 0)))),
            new ParameterizedTypeReference<>() {}
        );
        assertThat(zeroQty.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map<String, Object>> missingBody = restTemplate.exchange(
            "/api/orders",
            HttpMethod.POST,
            new HttpEntity<>("{}", headers),
            new ParameterizedTypeReference<>() {}
        );
        assertThat(missingBody.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void healthEndpointReturnsOk() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
            "/health",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "ok");
    }

    @Test
    void prometheusEndpointExposesHttpRequestHistogramMetrics() {
        restTemplate.getForEntity("/api/menu", String.class);

        ResponseEntity<String> metrics = restTemplate.getForEntity("/actuator/prometheus", String.class);

        assertThat(metrics.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(metrics.getBody())
            .contains("http_server_requests_seconds_count")
            .contains("http_server_requests_seconds_sum")
            .contains("http_server_requests_seconds_bucket");
    }
}
