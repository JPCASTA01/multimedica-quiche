package com.medident.medident.services;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Usuario;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import java.sql.DriverManager;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/** Explicit opt-in: only an isolated local PostgreSQL instance, with session-local tables. */
@EnabledIfSystemProperty(named = "inventario.test.postgres", matches = "true")
class InventarioHistorialPostgresTest {
    SingleConnectionDataSource dataSource;
    JdbcTemplate jdbc;
    InventarioHistorialService historial;
    Usuario usuario;

    @BeforeEach void setup() throws Exception {
        dataSource = new SingleConnectionDataSource(DriverManager.getConnection(
                "jdbc:postgresql://127.0.0.1:55438/postgres", "codex_historial", ""), true);
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("SET search_path TO pg_temp");
        jdbc.execute("""
            CREATE TEMP TABLE inventario_requerimiento (
              id BIGINT, clinica_id BIGINT, destino VARCHAR(32), fecha_envio TIMESTAMP,
              cantidad_total INTEGER, persona_recibe VARCHAR(180), username_envio VARCHAR(80))
            """);
        jdbc.execute("""
            CREATE TEMP TABLE inventario_solicitud (
              id BIGINT, clinica_id BIGINT, destino VARCHAR(32), requerimiento_id BIGINT,
              tipo VARCHAR(24), estado VARCHAR(24), fecha TIMESTAMP, persona_recibe VARCHAR(180),
              solicitante VARCHAR(80), oculta_en_hijo BOOLEAN DEFAULT FALSE)
            """);
        jdbc.execute("""
            CREATE TEMP TABLE inventario_solicitud_item (
              solicitud_id BIGINT, cantidad_solicitada INTEGER, cantidad_aprobada INTEGER)
            """);
        jdbc.execute("""
            CREATE TEMP TABLE historial_envio_inventario (
              id BIGINT, clinica_id BIGINT, fecha_envio TIMESTAMP, medicamento_nombre VARCHAR(180),
              medicamento_presentacion VARCHAR(120), cantidad INTEGER, persona_recibe VARCHAR(180),
              destino VARCHAR(32), username_envio VARCHAR(80))
            """);
        var clinica = mock(Clinica.class); when(clinica.getId()).thenReturn(1L);
        usuario = new Usuario(); usuario.setClinica(clinica); usuario.setRol("ADMIN");
        historial = new InventarioHistorialService(jdbc);
    }

    @AfterEach void cleanup() { if (dataSource != null) dataSource.destroy(); }

    void datos(String destino) {
        jdbc.update("INSERT INTO inventario_requerimiento VALUES (1,1,?,CURRENT_TIMESTAMP,10,'Encargada','farmacia')", destino);
        jdbc.update("""
            INSERT INTO inventario_solicitud (id,clinica_id,destino,requerimiento_id,tipo,estado,fecha,persona_recibe,solicitante)
            VALUES (10,1,?,1,'NUEVO_REQUERIMIENTO','APROBADA',CURRENT_TIMESTAMP,'Encargada','usuario'),
                   (11,1,?,NULL,'NUEVO_REQUERIMIENTO','PENDIENTE',CURRENT_TIMESTAMP,'Encargada','usuario'),
                   (12,1,?,NULL,'NUEVO_REQUERIMIENTO','RECHAZADA',CURRENT_TIMESTAMP,'Encargada','usuario'),
                   (13,1,?,1,'DEVOLUCION','PENDIENTE',CURRENT_TIMESTAMP,'Encargada','usuario'),
                   (14,2,?,NULL,'NUEVO_REQUERIMIENTO','PENDIENTE',CURRENT_TIMESTAMP,'Otra clínica','otro')
            """, destino,destino,destino,destino,destino);
        jdbc.update("INSERT INTO inventario_solicitud_item VALUES (10,10,10),(11,2,NULL),(12,3,NULL),(13,1,NULL),(14,99,NULL)");
    }

    @ParameterizedTest
    @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo","general"})
    void consultaRealCuentaPaginaYMapeaTodosLosEstados(String scope) {
        String destino = scope.equals("general") ? "ENFERMERIA" : InventarioSolicitudAccess.destino(scope).name();
        datos(destino);
        var page = historial.listar(usuario, scope, 1);
        assertThat(page.getTotalElements()).isEqualTo(scope.equals("general") ? 4 : 3);
        assertThat(page.getContent()).hasSize(scope.equals("general") ? 4 : 3);
        assertThat(page.getContent()).extracting(InventarioHistorialService.Fila::estado)
                .containsExactlyInAnyOrder(scope.equals("general")
                        ? new String[]{"APROBADA","PENDIENTE","RECHAZADA","PENDIENTE"}
                        : new String[]{"APROBADA","PENDIENTE","PENDIENTE"});
        assertThat(page.getContent().stream().filter(InventarioHistorialService.Fila::requerimiento).toList())
                .singleElement().satisfies(r -> {
                    assertThat(r.solicitudId()).isEqualTo(10L);
                    assertThat(r.protegido()).isTrue();
                    assertThat(r.cantidad()).isEqualTo(10);
                });
        assertThat(historial.listar(usuario, scope, 999).getNumber()).isZero();
        if (!scope.equals("general")) {
            String otro = scope.equals("enfermeria") ? "carrito-rojo" : "enfermeria";
            assertThat(historial.listar(usuario, otro, 1).getTotalElements()).isZero();
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void rechazosSoloEnGeneralSinOcultarlosManualmente(String scope) {
        String destino = InventarioSolicitudAccess.destino(scope).name();
        datos(destino);
        jdbc.update("""
            INSERT INTO inventario_solicitud (id,clinica_id,destino,requerimiento_id,tipo,estado,fecha)
            VALUES (15,1,?,1,'DEVOLUCION','RECHAZADA',CURRENT_TIMESTAMP),
                   (16,1,?,NULL,'DEVOLUCION','RECHAZADA',CURRENT_TIMESTAMP)
            """, destino, destino);
        var hijo = historial.listar(usuario, scope, 1);
        assertThat(hijo.getTotalElements()).isEqualTo(3);
        assertThat(hijo.getContent()).noneMatch(f -> "RECHAZADA".equals(f.estado()));
        var general = historial.listar(usuario, "general", 1);
        assertThat(general.getTotalElements()).isEqualTo(6);
        assertThat(general.getContent().stream().filter(f -> "RECHAZADA".equals(f.estado())))
                .extracting(InventarioHistorialService.Fila::solicitudId)
                .containsExactlyInAnyOrder(12L, 15L, 16L);
    }

    @Test void rechazoOcultoSeConservaEnPadreConEnviosAntiguos() {
        datos("ENFERMERIA");
        jdbc.update("UPDATE inventario_solicitud SET oculta_en_hijo=true WHERE id=12");
        jdbc.update("INSERT INTO historial_envio_inventario VALUES (50,1,CURRENT_TIMESTAMP,'Envío anterior','Unidad',1,'Encargada','ENFERMERIA','farmacia')");
        assertThat(historial.listar(usuario,"enfermeria",1).getTotalElements()).isEqualTo(3);
        var padre = historial.listar(usuario,"general",1);
        assertThat(padre.getTotalElements()).isEqualTo(5);
        assertThat(padre.getContent()).anyMatch(f -> Long.valueOf(12L).equals(f.solicitudId()));
        assertThat(padre.getContent()).anyMatch(f -> f.solicitudId()==null && !f.requerimiento());
    }
}
