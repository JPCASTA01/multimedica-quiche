package com.medident.medident.controllers;

import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import com.medident.medident.repositories.CuentaBancariaFarmaciaRepository;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.repositories.LaboratorioRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.AuditTrailService;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.GmFarmaciaInternaService;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.GmMovimientoCuentaService;
import com.medident.medident.services.HonorarioDoctorMatcherService;
import com.medident.medident.services.NotaOperatoriaCuentaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FarmaciaGeneralCuentaRolControllerTest {

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void gmRechazaFarmaciaGeneralParaRolNoAutorizado() {
        GmHabitacionService habitacionService = mock(GmHabitacionService.class);
        UsuarioRepository usuarioRepository = usuarioRepositoryConRol("operativo.gm", "ENFERMERIA");
        GmHabitacion habitacion = new GmHabitacion();
        habitacion.setId(5L);
        habitacion.setFechaHoraIngreso(LocalDateTime.now());
        when(habitacionService.getOrThrow(5L)).thenReturn(habitacion);

        GastosMedicosHabitacionesController controller = new GastosMedicosHabitacionesController(
                habitacionService,
                mock(GmFarmaciaInternaService.class),
                mock(InsumoRepository.class),
                mock(LaboratorioRepository.class),
                mock(GmMovimientoCuentaService.class),
                mock(GmMovimientoCuentaRepository.class),
                mock(PacienteRepository.class),
                mock(GmResumenHistoricoRepository.class),
                mock(CobroCuentaHospitalariaRepository.class),
                mock(CuentaBancariaFarmaciaRepository.class),
                mock(DoctorRepository.class),
                usuarioRepository,
                mock(HonorarioDoctorMatcherService.class),
                mock(AuditTrailService.class),
                mock(NotaOperatoriaCuentaService.class)
        );

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        controller.agregarGastoFarmacia(
                5L, "INTERNA", 44L, null, null, null, 1, null,
                "gm-rol-test", false, new MockHttpSession(), ra);

        verify(habitacionService, never()).agregarGastoFarmacia(
                any(), anyString(), any(), anyInt(), any());
        assertThat(ra.getFlashAttributes().get("error")).isEqualTo(
                "Solo usuarios con rol ADMIN o SECRETARIA pueden agregar items desde Farmacia General.");
    }

    @Test
    void emergenciaRechazaFarmaciaGeneralParaRolNoAutorizado() {
        EmergenciaHabitacionService habitacionService = mock(EmergenciaHabitacionService.class);
        UsuarioRepository usuarioRepository = usuarioRepositoryConRol("operativo.em", "RECEPCION");
        EmHabitacion habitacion = new EmHabitacion();
        habitacion.setId(8L);
        habitacion.setFechaHoraIngreso(LocalDateTime.now());
        when(habitacionService.getOrThrow(8L)).thenReturn(habitacion);

        EmergenciaHabitacionesController controller = new EmergenciaHabitacionesController(
                habitacionService,
                mock(com.medident.medident.services.EmergenciaEncamamientoService.class),
                mock(MedicamentoRepository.class),
                mock(InsumoRepository.class),
                mock(LaboratorioRepository.class),
                mock(GmMovimientoCuentaService.class),
                mock(GmMovimientoCuentaRepository.class),
                mock(PacienteRepository.class),
                usuarioRepository,
                mock(GmHabitacionService.class),
                mock(GmResumenHistoricoRepository.class),
                mock(CobroCuentaHospitalariaRepository.class),
                mock(CuentaBancariaFarmaciaRepository.class),
                mock(DoctorRepository.class),
                mock(HonorarioDoctorMatcherService.class),
                mock(AuditTrailService.class)
        );

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        controller.agregarGastoFarmacia(
                8L, "INTERNA", 77L, null, null, null, 1, null,
                "em-rol-test", false, new MockHttpSession(), ra);

        verify(habitacionService, never()).agregarFarmacia(
                any(), anyString(), any(), anyInt(), any());
        assertThat(ra.getFlashAttributes().get("error")).isEqualTo(
                "Solo usuarios con rol ADMIN o SECRETARIA pueden agregar items desde Farmacia General.");
    }

    private UsuarioRepository usuarioRepositoryConRol(String username, String rol) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setRol(rol);
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findByUsername(username)).thenReturn(Optional.of(usuario));
        when(repository.findByUsernameNormalized(username)).thenReturn(Optional.of(usuario));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "N/A"));
        return repository;
    }
}
