package com.emm.mygame.backend.platform.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.BackendApplication;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.fixtures.infrastructure.UnmigratedEntity;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.persistence.autoconfigure.EntityScan;

class SchemaValidationTest extends SharedPostgres {

  @EntityScan(basePackageClasses = UnmigratedEntity.class)
  static class UnmigratedEntityScan {}

  @Test
  void an_entity_whose_table_is_missing_stops_the_start() {
    var backend =
        new SpringApplicationBuilder(BackendApplication.class, UnmigratedEntityScan.class);

    assertThatThrownBy(() ->
            backend
                .run(
                    "--server.port=0",
                    "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                    "--spring.datasource.username=" + POSTGRES.getUsername(),
                    "--spring.datasource.password=" + POSTGRES.getPassword())
                .close())
        .hasStackTraceContaining("Schema validation: missing table [unmigrated]");
  }
}
