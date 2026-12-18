package edu.lab.food;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class HealthAndDemoTest {
  @Test void healthChecksActualDatabaseConnectivity() {
    var jdbc = mock(JdbcTemplate.class);
    when(jdbc.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
    assertThat(new HealthController(jdbc).health()).containsEntry("status", "ok");
    verify(jdbc).queryForObject("SELECT 1", Integer.class);
  }

  @Test void databaseFailureIsNotReportedAsHealthy() {
    var jdbc = mock(JdbcTemplate.class);
    when(jdbc.queryForObject("SELECT 1", Integer.class)).thenThrow(new IllegalStateException("database unavailable"));
    assertThatThrownBy(() -> new HealthController(jdbc).health()).isInstanceOf(IllegalStateException.class);
  }

  @Test void slowEndpointIsAbsentByDefault() {
    new ApplicationContextRunner().withUserConfiguration(SlowDemoController.class)
      .run(context -> assertThat(context).doesNotHaveBean(SlowDemoController.class));
  }

  @Test void slowEndpointRequiresExplicitOptIn() {
    new ApplicationContextRunner().withUserConfiguration(SlowDemoController.class)
      .withPropertyValues("demo.slow.enabled=true")
      .run(context -> assertThat(context).hasSingleBean(SlowDemoController.class));
  }
}
