package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class ContabilidadReporteInsumosFarmaciaTest {
    @Test void conservaAutoresYNoLosMezclaAlConsolidar() {
        var repository = mock(GmResumenHistoricoRepository.class);
        var cierre = new GmResumenHistorico();
        cierre.setFechaFinalizacion(LocalDate.of(2026,9,23).atTime(12,30));
        cierre.setHabitacionId(1L); cierre.setHabitacionNombre("Habitación 1");
        cierre.setPacienteNombre("Paciente de prueba");
        cierre.setFarmaciaDetalleJson("""
            [{"nombre":"Medicamento A","cantidad":2,"usuarioRegistro":"ana"},
             {"nombre":"Medicamento A","cantidad":3,"usuarioRegistro":"bea"},
             {"nombre":"Medicamento A","cantidad":1,"usuarioRegistro":"ana"}]
            """);
        cierre.setInsumosDetalleJson("[{\"nombre\":\"Gasa\",\"cantidad\":4}]");
        when(repository.findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(any(),any()))
                .thenReturn(List.of(cierre));
        var service = new ContabilidadReporteInsumosFarmaciaService(repository, new ObjectMapper());
        var result = service.generarReporte(LocalDate.of(2026,9,23), LocalDate.of(2026,9,23));
        assertThat(result.filas()).hasSize(3);
        assertThat(result.filas()).extracting(ContabilidadReporteInsumosFarmaciaService.ReporteFila::usuario)
                .containsExactlyInAnyOrder("ana", "bea", "Sin registro");
        assertThat(result.dashboard().cantidadTotal()).isEqualByComparingTo("10");
        assertThat(ReporteInsumosFiltros.aplicar(result.filas(),null,null,null,"[\"ana\",\"bea\"]"))
                .hasSize(2);
        assertThat(ReporteInsumosFiltros.aplicar(result.filas(),null,null,null,"[]")).isEmpty();
        assertThat(ReporteInsumosFiltros.aplicar(result.filas(),null,null,null,"[invalid")).isEmpty();
        assertThat(ReporteInsumosFiltros.aplicar(result.filas(),null,null,null,"[\"an\"]")).isEmpty();
        assertThat(ReporteInsumosFiltros.opciones(result.filas()).get(3)).contains("ana","bea","Sin registro");
        verify(repository).findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(
                LocalDate.of(2026,9,23).atStartOfDay(), LocalDate.of(2026,9,24).atStartOfDay().minusNanos(1));
    }
}
