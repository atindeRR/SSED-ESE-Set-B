package edu.lab.food;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({MenuController.class, HealthController.class})
class MenuControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void getMenuReturnsStarterItems() throws Exception {
    mockMvc.perform(get("/api/menu"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("Margherita Pizza"))
        .andExpect(jsonPath("$.length()").value(3));
  }

  @Test
  void postOrderReturnsOrderConfirmation() throws Exception {
    mockMvc.perform(post("/api/orders")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"items\":[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Demo order received"))
        .andExpect(jsonPath("$.orderId").exists());
  }

  @Test
  void healthEndpointReturnsOk() throws Exception {
    mockMvc.perform(get("/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ok"));
  }
}
