package com.medident.medident.repositories;

import com.medident.medident.model.RegistroActividad;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false, properties = {
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
class RegistroActividadResumenTest {
    @Autowired RegistroActividadRepository registros;

    @Test
    void agrupaElDiaYSeparaLosBloqueosApiDeLosAccesos() {
        var inicio = LocalDateTime.of(2026, 11, 25, 0, 0);
        var fin = inicio.plusDays(1);
        registrar(inicio, "LOGIN", "Acceso", "ip1");
        registrar(inicio.plusHours(1), "LOGIN", "Acceso", "ip1");
        registrar(inicio, "API_RATE_LIMIT", "ruta", "ip1");
        registrar(fin.minusSeconds(1), "API_RATE_LIMIT", "ruta", "ip2");
        registrar(fin, "API_RATE_LIMIT", "ruta", "ip2");
        assertThat(registros.gruposAcceso(inicio, fin, List.of("LOGIN")))
                .extracting(RegistroActividadRepository.GrupoAcceso::getDescripcion).containsExactly("Acceso");
        assertThat(registros.frecuenciaDetalle(inicio, fin, "API_RATE_LIMIT"))
                .extracting(RegistroActividadRepository.Frecuencia::getTotal).containsExactly(2L);
        assertThat(registros.frecuenciaIp(inicio, fin, "API_RATE_LIMIT"))
                .extracting(RegistroActividadRepository.Frecuencia::getTotal).containsExactlyInAnyOrder(1L, 1L);
    }

    private void registrar(LocalDateTime fecha, String accion, String descripcion, String ip) {
        var evento = new RegistroActividad();
        evento.setFechaHora(fecha);
        evento.setModulo("SEGURIDAD");
        evento.setResultado("OK");
        evento.setAccion(accion);
        evento.setDescripcion(descripcion);
        evento.setIp(ip);
        registros.save(evento);
    }
}
