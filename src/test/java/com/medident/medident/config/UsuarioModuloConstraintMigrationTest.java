package com.medident.medident.config;

import com.medident.medident.model.ModuloSistema;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class UsuarioModuloConstraintMigrationTest {

    @Test
    void restriccionIncluyeTodosLosModulosDelEnum() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        UsuarioModuloConstraintMigration migration =
                new UsuarioModuloConstraintMigration(jdbcTemplate);

        migration.run(null);

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).execute(sqlCaptor.capture());

        String sql = sqlCaptor.getValue();
        assertThat(sql).contains("usuario_modulos_modulo_check");
        for (ModuloSistema modulo : ModuloSistema.values()) {
            assertThat(sql).contains("'" + modulo.name() + "'");
        }
    }
}
