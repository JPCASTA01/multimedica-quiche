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

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HabitacionesDeduplicacionHelperTest {

    @Test
    void gmEncuentraFarmaciaDuplicadaPorOrigenEItem() throws Exception {
        GastosMedicosHabitacionesController controller = new GastosMedicosHabitacionesController(
                mock(GmHabitacionService.class),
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
                mock(AuditTrailService.class),
                mock(NotaOperatoriaCuentaService.class)
        );

        GmHabitacion habitacion = new GmHabitacion();
        GmGastoFarmaciaItem item = new GmGastoFarmaciaItem();
        item.setMedicamentoId(44L);
        item.setOrigen("INTERNA");
        habitacion.getGastosFarmacia().add(item);

        Method method = GastosMedicosHabitacionesController.class
                .getDeclaredMethod("findExistingFarmaciaItem", GmHabitacion.class, String.class, Long.class);
        method.setAccessible(true);

        Object found = method.invoke(controller, habitacion, "INTERNA", 44L);
        assertThat(found).isSameAs(item);
    }

    @Test
    void emergenciaEncuentraFarmaciaDuplicadaPorOrigenEItem() throws Exception {
        EmergenciaHabitacionesController controller = new EmergenciaHabitacionesController(
                mock(EmergenciaHabitacionService.class),
                mock(com.medident.medident.services.EmergenciaEncamamientoService.class),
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
                mock(AuditTrailService.class)
        );

        EmHabitacion habitacion = new EmHabitacion();
        EmGastoFarmaciaItem item = new EmGastoFarmaciaItem();
        item.setMedicamentoId(77L);
        item.setOrigen("ENFERMERIA");
        habitacion.getGastosFarmacia().add(item);

        Method method = EmergenciaHabitacionesController.class
                .getDeclaredMethod("findExistingFarmaciaItem", EmHabitacion.class, String.class, Long.class);
        method.setAccessible(true);

        Object found = method.invoke(controller, habitacion, "ENFERMERIA", 77L);
        assertThat(found).isSameAs(item);
    }
}
