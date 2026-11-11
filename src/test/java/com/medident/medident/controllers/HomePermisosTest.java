package com.medident.medident.controllers;

import com.medident.medident.config.SecurityModelAdvice;
import com.medident.medident.controller.HomeController;
import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Cita;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CajaFarmaciaRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.DashboardInicioService;
import com.medident.medident.services.GmHabitacionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HomePermisosTest {
    @Test
    void inicioRenderizaConsultasYCirugiasPaginadas() throws Exception {
        LocalDate hoy = LocalDate.of(2026, 11, 10);
        List<HomeController.AgendaItem> citasHoy = citas(hoy, 5);
        List<HomeController.AgendaItem> citasFiltro = citas(hoy.plusDays(1), 4);
        var resumen = new DashboardInicioService.Resumen(18L, new DashboardInicioService.Ocupacion(12, 8, 4),
                7L, new DashboardInicioService.Farmacia("Abierta", true, hoy.atTime(7, 30)));
        List<HomeController.AgendaItem> cirugias = cirugias(hoy, 5);

        try (var fixture = new TemplateAssetRenderingTest.Fixture()) {
            fixture.context.setVariable("esAdmin", true);
            fixture.context.setVariable("usuarioNombreTopbar", "A. General");
            fixture.context.setVariable("dashboard", resumen);
            fixture.context.setVariable("verConsultas", true);
            fixture.context.setVariable("verCirugias", true);
            fixture.context.setVariable("consultasHoy", citasHoy);
            fixture.context.setVariable("consultasFiltro", citasFiltro);
            fixture.context.setVariable("fechaConsultasSeleccionada", hoy.plusDays(1));
            fixture.context.setVariable("cirugiasHoy", cirugias);
            fixture.context.setVariable("cirugiasFiltro", cirugias(hoy.plusDays(2), 4));
            fixture.context.setVariable("fechaCirugiasSeleccionada", hoy.plusDays(2));
            fixture.context.setVariable("consultasHoyCount", citasHoy.size());
            fixture.context.setVariable("cirugiasHoyCount", cirugias.size());
            fixture.context.setVariable("alertasStock", List.of());
            fixture.context.setVariable("alertasStockCount", 0);
            fixture.context.setVariable("alertasStockAccionesMasivas", List.of());

            String html = fixture.engine.process("index", fixture.context);
            assertThat(html).contains("Pacientes vistos hoy", ">18</strong>", "5 citas", "5 cirugías", "Abierta",
                            "Cirugías de hoy", "Cirugías por fecha", "Ver cirugía", "Paciente de cirugía 5",
                            "fechaConsultasPicker", "fechaCirugiasPicker", "data-db-next",
                            "data-quirofano=\"Quirófano 1\"", "/cirugias/5#notas-operatorias")
                    .doesNotContain("db-stock-table", "Atenciones de los últimos 7 días");
            if (Boolean.getBoolean("renderDashboardFixture")) {
                Path output = Path.of("target/dashboard-inicio-fixture.html");
                Files.writeString(output, html);
            }
            fixture.context.setVariable("consultasHoy", citasHoy.subList(0, 1));
            fixture.context.setVariable("consultasFiltro", List.of());
            fixture.context.setVariable("cirugiasFiltro", List.of());
            assertThat(fixture.engine.process("index", fixture.context))
                    .contains("Paciente ficticio 1", "No hay citas programadas", "No hay cirugías programadas")
                    .doesNotContain("Paciente ficticio 2");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/inicio"})
    void inicioConservaPermisosDelAdvice(String ruta) throws Exception {
        var usuarios = mock(UsuarioRepository.class);
        var usuario = mock(Usuario.class);
        var clinica = mock(Clinica.class);
        when(usuario.getClinica()).thenReturn(clinica);
        when(clinica.getId()).thenReturn(1L);
        when(usuarios.findByUsername("operador")).thenReturn(Optional.of(usuario));
        var citas = mock(CitaRepository.class);
        Cita cita = mock(Cita.class);
        when(cita.getId()).thenReturn(1L);
        when(cita.getPaciente()).thenReturn(new Paciente("Nombre", "Confidencial", null, null, null, null, null));
        when(cita.getFechaHora()).thenReturn(LocalDate.of(2020, 1, 15).atTime(9, 30));
        when(cita.getMotivo()).thenReturn("Motivo clínico confidencial de prueba");
        when(citas.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(eq(1L), any(), any()))
                .thenReturn(List.of(cita));
        var habitaciones = mock(GmHabitacionService.class);
        var cobros = mock(CobroCuentaHospitalariaRepository.class);
        var cajas = mock(CajaFarmaciaRepository.class);
        var dashboard = new DashboardInicioService(habitaciones, cobros, cajas);
        var procedimientos = mock(CalProcedimientoRepository.class);
        CalProcedimiento procedimiento = mock(CalProcedimiento.class);
        when(procedimiento.getId()).thenReturn(2L);
        when(procedimiento.getFechaHora()).thenReturn(LocalDate.of(2020, 1, 16).atTime(9, 30));
        when(procedimiento.getPacienteNombreSnapshot()).thenReturn("Paciente de cirugía confidencial");
        when(procedimiento.getTituloCirugiaSnapshot()).thenReturn("Cirugía de prueba <script>");
        when(procedimientos.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(eq(1L), any(), any()))
                .thenReturn(List.of(procedimiento));
        var controller = new HomeController(citas, procedimientos, usuarios, dashboard);
        var advice = new SecurityModelAdvice();
        var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(advice).build();

        for (String[] roles : new String[][] {
                {"ROLE_USER"}, {"ROLE_USER", "MOD_PACIENTES"},
                {"ROLE_USER", "MOD_PACIENTES", "MOD_CIRUGIA_MENOR"},
                {"ROLE_USER", "MOD_CITAS"}, {"ROLE_USER", "MOD_CIRUGIAS"}, {"ROLE_USER", "MOD_EMERGENCIA_247"},
                {"ROLE_USER", "MOD_GASTOS_MEDICOS", "MOD_EMERGENCIA_247", "MOD_FARMACIA", "MOD_CITAS"},
                {"ROLE_ADMIN"}}) {
            clearInvocations(habitaciones, cobros, cajas, citas, procedimientos);
            var auth = new UsernamePasswordAuthenticationToken("operador", "unused",
                    AuthorityUtils.createAuthorityList(roles));
            Set<String> permisos = advice.modulosPermitidos(auth);
            boolean verPacientesVistos = permisos.contains("PACIENTES")
                    && !java.util.Collections.disjoint(permisos, Set.of("CIRUGIA_MENOR", "GASTOS_MEDICOS", "EMERGENCIA_247"));
            var resultado = mvc.perform(get(ruta).param("fechaConsultas", "2020-01-15")
                            .param("fechaCirugias", "2020-01-16").principal(auth))
                    .andExpect(status().isOk())
                    .andExpect(view().name("index"))
                    .andExpect(model().attribute("esAdmin", advice.esAdmin(auth)))
                    .andExpect(model().attribute("modulosPermitidos", permisos))
                    .andReturn();
            try (var fixture = new TemplateAssetRenderingTest.Fixture()) {
                fixture.context.setVariables(resultado.getModelAndView().getModel());
                fixture.context.setVariable("alertasStockCount", 0);
                fixture.context.setVariable("alertasStock", java.util.List.of());
                fixture.context.setVariable("alertasStockAccionesMasivas", java.util.List.of());
                String sidebar = fixture.engine.process("layout/sidebar", fixture.context);
                String topbar = fixture.engine.process("layout/topbar", fixture.context);
                assertThat(sidebar).contains("href=\"/inicio\"");
                if (advice.esAdmin(auth)) {
                    assertThat(sidebar).contains("href=\"/emergencia\"");
                    assertThat(topbar).contains("href=\"/pacientes\"", "href=\"/solicitudes-inventario/general\"");
                } else {
                    assertThat(sidebar.contains("href=\"/emergencia\""))
                            .isEqualTo(permisos.contains("EMERGENCIA_247"));
                    assertThat(topbar).doesNotContain("href=\"/solicitudes-inventario/general\"");
                    assertThat(topbar.contains("href=\"/pacientes\""))
                            .isEqualTo(permisos.contains("PACIENTES"));
                }
                String inicio = fixture.engine.process("index", fixture.context);
                assertThat(inicio).contains("No hay alertas de stock.")
                        .doesNotContain("Datos Actualizados", "db-overview", "PROCEDIMIENTOS Y CIRUGÍAS DE HOY", "<h1");
                assertThat(inicio.contains("Consultas de hoy")).isEqualTo(permisos.contains("CITAS"));
                assertThat(inicio.contains("Consultas por fecha")).isEqualTo(permisos.contains("CITAS"));
                assertThat(inicio.contains("Nombre Confidencial")).isEqualTo(permisos.contains("CITAS"));
                assertThat(inicio.contains("Motivo clínico confidencial de prueba")).isEqualTo(permisos.contains("CITAS"));
                assertThat(inicio.contains("class=\"db-indicator\" href=\"/pacientes\""))
                        .isEqualTo(verPacientesVistos);
                assertThat(inicio.contains("class=\"db-indicator\" href=\"/gastos-medicos/habitaciones\""))
                        .isEqualTo(permisos.contains("GASTOS_MEDICOS"));
                assertThat(inicio.contains("class=\"db-indicator\" href=\"/emergencia\""))
                        .isEqualTo(permisos.contains("EMERGENCIA_247"));
                assertThat(inicio.contains("class=\"db-indicator\" href=\"/farmacia/atencion\""))
                        .isEqualTo(permisos.contains("FARMACIA"));
                assertThat(inicio.contains("Cirugías de hoy")).isEqualTo(permisos.contains("CIRUGIAS"));
                assertThat(inicio.contains("Cirugías por fecha")).isEqualTo(permisos.contains("CIRUGIAS"));
                assertThat(inicio.contains("Paciente de cirugía confidencial")).isEqualTo(permisos.contains("CIRUGIAS"));
                assertThat(inicio.contains("Cirugía de prueba &lt;script&gt;")).isEqualTo(permisos.contains("CIRUGIAS"));
                assertThat(inicio).doesNotContain("Cirugía de prueba <script>");
            }
            verify(cobros, times(verPacientesVistos ? 1 : 0))
                    .pacientesDePrimerosCierres(eq(1L), any(), any(), any());
            verify(habitaciones, times(permisos.contains("GASTOS_MEDICOS") ? 1 : 0)).listar();
            verify(cobros, times(permisos.contains("EMERGENCIA_247") ? 1 : 0))
                    .fechasPrimerCierre(eq(1L), any(), any(), any());
            verify(procedimientos, times(permisos.contains("CIRUGIAS") ? 2 : 0))
                    .findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(eq(1L), any(), any());
            if (permisos.contains("CIRUGIAS")) {
                verify(procedimientos).findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                        eq(1L), eq(LocalDate.of(2020, 1, 16).atStartOfDay()), any());
            }
            verify(citas, times(permisos.contains("CITAS") ? 2 : 0))
                    .findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(eq(1L), any(), any());
            verify(cajas, times(permisos.contains("FARMACIA") ? 1 : 0)).findByClinica_IdAndFecha(eq(1L), any());
        }
    }

    private static List<HomeController.AgendaItem> citas(LocalDate fecha, int cantidad) {
        return IntStream.rangeClosed(1, cantidad).mapToObj(i -> new HomeController.AgendaItem(
                "CONSULTA", (long) i, "Reconsulta · Dra. Ejemplo", "Paciente ficticio " + i,
                "-", "-", "Revisión de prueba", fecha.atTime(8 + i, 0),
                "/citas/" + i + "/editar?returnTo=/inicio")).toList();
    }

    private static List<HomeController.AgendaItem> cirugias(LocalDate fecha, int cantidad) {
        return IntStream.rangeClosed(1, cantidad).mapToObj(i ->
                new HomeController.AgendaItem("PROCEDIMIENTO", (long) i, "Cirugía de prueba " + i,
                        "Paciente de cirugía " + i, "-", "Quirófano 1", "Equipo de prueba",
                        fecha.atTime(8 + i, 30), "/cirugias/" + i + "#notas-operatorias")).toList();
    }
}
