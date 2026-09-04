package com.medident.medident.controllers;

import com.medident.medident.model.CmGastoFarmaciaItem;
import com.medident.medident.model.CmHabitacion;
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
import com.medident.medident.services.CirugiaMenorHabitacionService;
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
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HabitacionesDuplicadoConfirmacionControllerTest {

    @Test
    void gmAdvierteYConfirmaUnaNuevaDosisConLaMismaLlave() {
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
        item.setOrigen("ENFERMERIA");
        item.setNombre("Paracetamol");
        habitacion.getGastosFarmacia().add(item);

        when(habitacionService.getOrThrow(5L)).thenReturn(habitacion);
        MockHttpSession session = new MockHttpSession();
        RedirectAttributesModelMap primeraRespuesta = new RedirectAttributesModelMap();

        controller.agregarGastoFarmacia(
                5L,
                "ENFERMERIA",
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

        verify(habitacionService, never()).agregarGastoFarmacia(
                any(), anyString(), any(), any(Integer.class), nullable(Long.class));
        assertDuplicateDoseWarning(primeraRespuesta, "Paracetamol");

        RedirectAttributesModelMap segundaRespuesta = new RedirectAttributesModelMap();
        controller.agregarGastoFarmacia(
                5L,
                "ENFERMERIA",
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

        verify(habitacionService, times(1)).agregarGastoFarmacia(5L, "ENFERMERIA", 44L, 2, null);
    }

    @Test
    void emergenciaAdvierteYConfirmaUnaNuevaDosisConLaMismaLlave() {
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

        verify(habitacionService, never()).agregarFarmacia(
                any(), anyString(), any(), any(Integer.class), nullable(Long.class));
        assertDuplicateDoseWarning(primeraRespuesta, "Ampicilina");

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

        verify(habitacionService, times(1)).agregarFarmacia(8L, "ENFERMERIA", 77L, 3, null);
    }

    @Test
    void cirugiaMenorAdvierteYConfirmaUnaNuevaDosisConLaMismaLlave() {
        CirugiaMenorHabitacionService habitacionService = mock(CirugiaMenorHabitacionService.class);
        AuditTrailService auditTrailService = mock(AuditTrailService.class);

        CirugiaMenorHabitacionesController controller = new CirugiaMenorHabitacionesController(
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

        CmHabitacion habitacion = new CmHabitacion();
        habitacion.setId(11L);
        habitacion.setFechaHoraIngreso(LocalDateTime.now());
        CmGastoFarmaciaItem item = new CmGastoFarmaciaItem();
        item.setMedicamentoId(88L);
        item.setOrigen("ENFERMERIA");
        item.setNombre("Ceftriaxona");
        habitacion.getGastosFarmacia().add(item);

        when(habitacionService.getOrThrow(11L)).thenReturn(habitacion);
        MockHttpSession session = new MockHttpSession();
        RedirectAttributesModelMap primeraRespuesta = new RedirectAttributesModelMap();

        controller.agregarGastoFarmacia(
                11L,
                "ENFERMERIA",
                88L,
                null,
                null,
                null,
                1,
                null,
                "cm-key-1",
                false,
                session,
                primeraRespuesta
        );

        verify(habitacionService, never()).agregarFarmacia(
                any(), anyString(), any(), any(Integer.class), nullable(Long.class));
        assertDuplicateDoseWarning(primeraRespuesta, "Ceftriaxona");

        RedirectAttributesModelMap segundaRespuesta = new RedirectAttributesModelMap();
        controller.agregarGastoFarmacia(
                11L,
                "ENFERMERIA",
                88L,
                null,
                null,
                null,
                1,
                null,
                "cm-key-1",
                true,
                session,
                segundaRespuesta
        );

        verify(habitacionService, times(1)).agregarFarmacia(11L, "ENFERMERIA", 88L, 1, null);
    }

    private static void assertDuplicateDoseWarning(
            RedirectAttributesModelMap response,
            String medicationName
    ) {
        assertThat(response.getFlashAttributes().get("showDuplicateItemModal")).isEqualTo(Boolean.TRUE);
        assertThat(response.getFlashAttributes().get("duplicateItemTitle")).isEqualTo("Medicamento ya registrado");
        assertThat(response.getFlashAttributes().get("duplicateItemConfirmLabel")).isEqualTo("Sí, agregar otra dosis");
        assertThat(response.getFlashAttributes().get("duplicateItemMessage").toString())
                .isEqualTo("Ya existe un registro de " + medicationName
                        + " en la cuenta. Si continúas, se agregará una nueva línea con la cantidad indicada y la fecha y hora actuales.");
    }
}
