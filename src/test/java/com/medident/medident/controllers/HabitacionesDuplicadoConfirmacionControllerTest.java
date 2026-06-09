package com.medident.medident.controllers;

import com.medident.medident.model.EmGastoFarmaciaItem;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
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
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HabitacionesDuplicadoConfirmacionControllerTest {

    @Test
    void gmConfirmarDuplicadoConMismaLlaveSiIncrementaCantidad() {
        GmHabitacionService habitacionService = mock(GmHabitacionService.class);
        AuditTrailService auditTrailService = mock(AuditTrailService.class);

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
                mock(UsuarioRepository.class),
                mock(HonorarioDoctorMatcherService.class),
                auditTrailService,
                mock(NotaOperatoriaCuentaService.class)
        );

        GmHabitacion habitacion = new GmHabitacion();
        habitacion.setId(5L);
        habitacion.setFechaHoraIngreso(LocalDateTime.now());
        GmGastoFarmaciaItem item = new GmGastoFarmaciaItem();
        item.setMedicamentoId(44L);
        item.setOrigen("INTERNA");
        item.setNombre("Paracetamol");
        habitacion.getGastosFarmacia().add(item);

        when(habitacionService.getOrThrow(5L)).thenReturn(habitacion);
        MockHttpSession session = new MockHttpSession();
        RedirectAttributesModelMap primeraRespuesta = new RedirectAttributesModelMap();

        controller.agregarGastoFarmacia(
                5L,
                "INTERNA",
                44L,
                null,
                null,
                null,
                2,
                null,
                "gm-key-1",
                false,
                session,
                primeraRespuesta
        );

        verify(habitacionService, never()).agregarGastoFarmacia(any(), anyString(), any(), any(Integer.class));
        assertThat(primeraRespuesta.getFlashAttributes()).containsKey("showDuplicateItemModal");
        assertThat(primeraRespuesta.getFlashAttributes().get("showDuplicateItemModal")).isEqualTo(Boolean.TRUE);

        RedirectAttributesModelMap segundaRespuesta = new RedirectAttributesModelMap();
        controller.agregarGastoFarmacia(
                5L,
                "INTERNA",
                44L,
                null,
                null,
                null,
                2,
                null,
                "gm-key-1",
                true,
                session,
                segundaRespuesta
        );

        verify(habitacionService, times(1)).agregarGastoFarmacia(5L, "INTERNA", 44L, 2);
    }

    @Test
    void emergenciaConfirmarDuplicadoConMismaLlaveSiIncrementaCantidad() {
        EmergenciaHabitacionService habitacionService = mock(EmergenciaHabitacionService.class);
        AuditTrailService auditTrailService = mock(AuditTrailService.class);

        EmergenciaHabitacionesController controller = new EmergenciaHabitacionesController(
                habitacionService,
                mock(MedicamentoRepository.class),
                mock(InsumoRepository.class),
                mock(LaboratorioRepository.class),
                mock(GmMovimientoCuentaService.class),
                mock(GmMovimientoCuentaRepository.class),
                mock(PacienteRepository.class),
                mock(UsuarioRepository.class),
                mock(GmHabitacionService.class),
                mock(GmResumenHistoricoRepository.class),
                mock(CobroCuentaHospitalariaRepository.class),
                mock(CuentaBancariaFarmaciaRepository.class),
                mock(DoctorRepository.class),
                mock(HonorarioDoctorMatcherService.class),
                auditTrailService
        );

        EmHabitacion habitacion = new EmHabitacion();
        habitacion.setId(8L);
        habitacion.setFechaHoraIngreso(LocalDateTime.now());
        EmGastoFarmaciaItem item = new EmGastoFarmaciaItem();
        item.setMedicamentoId(77L);
        item.setOrigen("ENFERMERIA");
        item.setNombre("Ampicilina");
        habitacion.getGastosFarmacia().add(item);

        when(habitacionService.getOrThrow(8L)).thenReturn(habitacion);
        MockHttpSession session = new MockHttpSession();
        RedirectAttributesModelMap primeraRespuesta = new RedirectAttributesModelMap();

        controller.agregarGastoFarmacia(
                8L,
                "ENFERMERIA",
                77L,
                null,
                null,
                null,
                3,
                null,
                "em-key-1",
                false,
                session,
                primeraRespuesta
        );

        verify(habitacionService, never()).agregarFarmacia(any(), anyString(), any(), any(Integer.class));
        assertThat(primeraRespuesta.getFlashAttributes()).containsKey("showDuplicateItemModal");
        assertThat(primeraRespuesta.getFlashAttributes().get("showDuplicateItemModal")).isEqualTo(Boolean.TRUE);

        RedirectAttributesModelMap segundaRespuesta = new RedirectAttributesModelMap();
        controller.agregarGastoFarmacia(
                8L,
                "ENFERMERIA",
                77L,
                null,
                null,
                null,
                3,
                null,
                "em-key-1",
                true,
                session,
                segundaRespuesta
        );

        verify(habitacionService, times(1)).agregarFarmacia(8L, "ENFERMERIA", 77L, 3);
    }
}
