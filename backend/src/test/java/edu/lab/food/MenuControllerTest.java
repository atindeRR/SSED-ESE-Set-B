package edu.lab.food;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class MenuControllerTest {
  private final MenuController controller = new MenuController();

  @Test void suppliedMenuHasThreePricedItems() {
    assertThat(controller.menu()).hasSize(3);
    assertThat(controller.menu()).allSatisfy(item -> {
      assertThat(item).containsKeys("id", "name", "price");
      assertThat((Integer) item.get("price")).isPositive();
    });
  }

  @Test void demoOrderAcknowledgesSelectedItems() {
    var items = List.of(controller.menu().get(0), controller.menu().get(2));
    var result = controller.order(Map.of("items", items));
    assertThat(result.get("items")).isEqualTo(items);
    assertThat(result.get("message")).isEqualTo("Demo order received");
    assertThat((String) result.get("orderId")).startsWith("FOOD-");
  }
}
