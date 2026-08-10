package com.medident.medident.config;

import com.medident.medident.model.AlertaStockDescartada;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AlertaStockOrigenConstraintMigrationTest {

    @Test
    void restriccionIncluyeTodosLosOrigenesDelEnum() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        AlertaStockOrigenConstraintMigration migration =
                new AlertaStockOrigenConstraintMigration(jdbcTemplate);

        migration.run(null);

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).execute(sqlCaptor.capture());

        String sql = sqlCaptor.getValue();
        assertThat(sql)
                .contains("alertas_stock_descartadas")
                .contains("alertas_stock_descartadas_inventario_origen_check")
                .contains("DROP CONSTRAINT IF EXISTS")
                .contains("CHECK (inventario_origen IN");

        for (AlertaStockDescartada.InventarioOrigen origen
                : AlertaStockDescartada.InventarioOrigen.values()) {
            assertThat(sql).contains("'" + origen.name() + "'");
        }
    }
}
