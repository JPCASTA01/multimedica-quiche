package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.CambioLinea;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.Solicitud;
import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CorreccionCuentaCerradaServiceTest {
    @Mock VentaFarmaciaRepository ventaRepo;
    @Mock GmResumenHistoricoRepository resumenRepo;
    @Mock CobroCuentaHospitalariaRepository cobroRepo;
    @Mock MedicamentoRepository medicamentoRepo;
    @Mock InventarioEnfermeriaItemRepository enfermeriaRepo;
    @Mock InventarioSalaOperacionesRepository salaRepo;
    @Mock InventarioFisicoHijoItemRepository hijoRepo;
    @Mock CajaFarmaciaRepository cajaRepo;
    @Mock UsuarioRepository usuarioRepo;
    @Mock CorreccionCuentaCerradaRepository correccionRepo;

    private CorreccionCuentaCerradaService service;
    private VentaFarmacia venta;
    private Medicamento medicamento;
    private Usuario operador;
    private Usuario admin;
    private CajaFarmacia caja;

    @BeforeEach
    void setUp() {
        service = new CorreccionCuentaCerradaService(ventaRepo, resumenRepo, cobroRepo, medicamentoRepo,
                enfermeriaRepo, salaRepo, hijoRepo, cajaRepo, usuarioRepo, correccionRepo,
                new BCryptPasswordEncoder(), new ObjectMapper().findAndRegisterModules());

        Clinica clinica = new Clinica();
        ReflectionTestUtils.setField(clinica, "id", 7L);
        operador = usuario(11L, "operador", "Operador Uno", "USER", clinica, "operador123");
        admin = usuario(12L, "admin2", "Admin Dos", "ADMIN", clinica, "secreto123");

        medicamento = new Medicamento();
        ReflectionTestUtils.setField(medicamento, "id", 33L);
        medicamento.setClinica(clinica);
        medicamento.setTipoFarmacia(TipoFarmacia.PUBLICO);
        medicamento.setNombre("Medicamento A");
        medicamento.setStockActual(4);

        caja = new CajaFarmacia();
        ReflectionTestUtils.setField(caja, "id", 44L);
        caja.setClinica(clinica);
        caja.setTotalEfectivo(new BigDecimal("20.00"));
        caja.setTotalTarjeta(BigDecimal.ZERO);
        caja.setTotalTransferencia(BigDecimal.ZERO);

        venta = new VentaFarmacia();
        ReflectionTestUtils.setField(venta, "id", 55L);
        venta.setClinica(clinica);
        venta.setCaja(caja);
        venta.setMetodoPago(MetodoPagoFarmacia.EFECTIVO);
        venta.setTotal(new BigDecimal("20.00"));
        VentaFarmaciaDetalle detalle = new VentaFarmaciaDetalle();
        ReflectionTestUtils.setField(detalle, "id", 66L);
        detalle.setVenta(venta);
        detalle.setMedicamento(medicamento);
        detalle.setNombreSnapshot("Medicamento A");
        detalle.setPrecioUnitario(new BigDecimal("10.00"));
        detalle.setCantidad(2);
        detalle.setSubtotal(new BigDecimal("20.00"));
        venta.setDetalles(new java.util.ArrayList<>(List.of(detalle)));

        when(usuarioRepo.findByUsernameNormalized("operador")).thenReturn(Optional.of(operador));
        when(usuarioRepo.findByUsernameNormalized("admin2")).thenReturn(Optional.of(admin));
    }

    @Test
    void reduceCantidadActualizaStockCajaTotalYAuditoria() {
        prepararVentaBloqueada();
        Solicitud req = new Solicitud(0L, List.of(new CambioLinea("detalle:66", 1)), List.of(), "admin2", "secreto123");

        var resultado = service.corregirFarmacia(55L, req, "operador");

        assertEquals(new BigDecimal("10.00"), resultado.total());
        assertEquals(5, medicamento.getStockActual());
        assertEquals(new BigDecimal("10.00"), caja.getTotalEfectivo());
        assertEquals(1, venta.getDetalles().getFirst().getCantidad());
        verify(correccionRepo).save(any(CorreccionCuentaCerrada.class));
    }

    @Test
    void rechazaCredencialesAdminIncorrectas() {
        Solicitud req = new Solicitud(0L, List.of(new CambioLinea("detalle:66", 1)), List.of(), "admin2", "incorrecta");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.corregirFarmacia(55L, req, "operador"));
        assertEquals("Credenciales de administrador incorrectas.", ex.getMessage());
        verifyNoInteractions(ventaRepo);
    }

    @Test
    void rechazaVersionDesactualizada() {
        prepararVentaBloqueada();
        Solicitud req = new Solicitud(9L, List.of(new CambioLinea("detalle:66", 1)), List.of(), "admin2", "secreto123");
        assertThrows(IllegalStateException.class, () -> service.corregirFarmacia(55L, req, "operador"));
        verifyNoInteractions(medicamentoRepo);
    }

    @Test
    void bloqueaAumentoCuandoNoHayStock() {
        medicamento.setStockActual(1);
        prepararVentaBloqueada();
        Solicitud req = new Solicitud(0L, List.of(new CambioLinea("detalle:66", 5)), List.of(), "admin2", "secreto123");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.corregirFarmacia(55L, req, "operador"));
        assertTrue(ex.getMessage().contains("Stock insuficiente"));
        assertEquals(1, medicamento.getStockActual());
        verifyNoInteractions(correccionRepo);
    }

    @Test
    void reduceLaboratorioHospitalarioActualizaResumenCobroYAuditoria() {
        GmResumenHistorico resumen = new GmResumenHistorico();
        resumen.setResumenUuid("resumen-1");
        resumen.setHabitacionId(1L);
        resumen.setFarmaciaDetalleJson("[]");
        resumen.setInsumosDetalleJson("[]");
        resumen.setLaboratoriosDetalleJson("[{\"nombre\":\"Laboratorio A\",\"precio\":10,\"cantidad\":2,\"subtotal\":20}]");
        resumen.setHonorariosDetalleJson("[]");
        resumen.setTotalFarmacia(BigDecimal.ZERO);
        resumen.setTotalInsumos(BigDecimal.ZERO);
        resumen.setTotalLaboratorios(new BigDecimal("20.00"));
        resumen.setTotalHonorarios(BigDecimal.ZERO);
        resumen.setTotalGeneral(new BigDecimal("20.00"));

        CobroCuentaHospitalaria cobro = new CobroCuentaHospitalaria();
        cobro.setClinica(operador.getClinica());
        cobro.setResumenUuid("resumen-1");
        cobro.setMetodoPago(MetodoPagoHospitalario.EFECTIVO);
        cobro.setTotal(new BigDecimal("20.00"));
        cobro.setPagosDetalle(new java.util.ArrayList<>());

        when(resumenRepo.findForUpdateByResumenUuid("resumen-1")).thenReturn(Optional.of(resumen));
        when(cobroRepo.findTopByResumenUuidOrderByFechaHoraDesc("resumen-1")).thenReturn(Optional.of(cobro));
        Solicitud req = new Solicitud(0L,
                List.of(new CambioLinea("LABORATORIOS:0", 1)), List.of(), "admin2", "secreto123");

        var resultado = service.corregirHospitalaria("resumen-1", req, "operador");

        assertEquals(new BigDecimal("10.00"), resultado.total());
        assertEquals(new BigDecimal("10.00"), resumen.getTotalLaboratorios());
        assertEquals(new BigDecimal("10.00"), resumen.getTotalGeneral());
        assertEquals(new BigDecimal("10.00"), cobro.getTotal());
        verify(resumenRepo).save(resumen);
        verify(cobroRepo).save(cobro);
        verify(correccionRepo).save(any(CorreccionCuentaCerrada.class));
    }

    @Test
    void eliminaHonorarioSinConsultarNiModificarInventarios() {
        var resumen = prepararCuentaEnfermeria();

        var resultado = service.corregirHospitalaria("resumen-enfermeria", solicitudEnfermeria(1, 0), "operador");

        assertEquals(new BigDecimal("5.00"), resultado.total());
        assertEquals("[]", resumen.getHonorariosDetalleJson());
        verifyNoInteractions(medicamentoRepo, enfermeriaRepo, salaRepo, hijoRepo);
        verify(resumenRepo).save(resumen);
        verify(correccionRepo).save(any(CorreccionCuentaCerrada.class));
    }

    @Test
    void eliminaMedicamentoEnfermeriaDevuelveStockYConservaHonorario() {
        var resumen = prepararCuentaEnfermeria();
        var item = prepararStockEnfermeria(4);

        var resultado = service.corregirHospitalaria("resumen-enfermeria", solicitudEnfermeria(0, 1), "operador");

        assertEquals(new BigDecimal("225.00"), resultado.total());
        assertEquals("[]", resumen.getFarmaciaDetalleJson());
        assertEquals(5, item.getStockEnfermeria());
        verify(enfermeriaRepo).save(item);
        verify(medicamentoRepo, never()).save(any());
        verify(correccionRepo).save(any(CorreccionCuentaCerrada.class));
    }

    @Test
    void aumentaCantidadEnfermeriaDescuentaSoloStockHijo() {
        prepararCuentaEnfermeria();
        var item = prepararStockEnfermeria(4);

        var resultado = service.corregirHospitalaria("resumen-enfermeria", solicitudEnfermeria(2, 1), "operador");

        assertEquals(new BigDecimal("235.00"), resultado.total());
        assertEquals(3, item.getStockEnfermeria());
        verify(enfermeriaRepo).save(item);
        verify(medicamentoRepo, never()).save(any());
    }

    @Test
    void rechazaAumentoEnfermeriaSinStock() {
        prepararCuentaEnfermeria();
        var item = prepararStockEnfermeria(0);

        var ex = assertThrows(IllegalArgumentException.class, () ->
                service.corregirHospitalaria("resumen-enfermeria", solicitudEnfermeria(2, 1), "operador"));

        assertTrue(ex.getMessage().contains("Stock insuficiente"));
        assertEquals(0, item.getStockEnfermeria());
        verify(enfermeriaRepo, never()).save(any());
        verify(resumenRepo, never()).save(any());
        verifyNoInteractions(correccionRepo);
    }

    @Test
    void rechazaMedicamentoDeOtroTipoParaOrigenEnfermeria() {
        prepararCuentaEnfermeria();
        medicamento.setTipoFarmacia(TipoFarmacia.INTERNA);
        when(medicamentoRepo.findForUpdateByIdAndClinicaId(33L, 7L)).thenReturn(Optional.of(medicamento));

        assertThrows(IllegalArgumentException.class, () ->
                service.corregirHospitalaria("resumen-enfermeria", solicitudEnfermeria(2, 1), "operador"));

        verifyNoInteractions(enfermeriaRepo, correccionRepo);
        verify(resumenRepo, never()).save(any());
    }

    private GmResumenHistorico prepararCuentaEnfermeria() {
        GmResumenHistorico resumen = new GmResumenHistorico();
        resumen.setResumenUuid("resumen-enfermeria");
        resumen.setHabitacionId(1L);
        resumen.setFarmaciaDetalleJson("""
                [{"medicamentoId":33,"nombre":"JERINGA 10CC","presentacion":"UNIDAD",
                  "origen":"ENFERMERIA","precioUnitario":5,"cantidad":1,"subtotal":5}]
                """);
        resumen.setInsumosDetalleJson("[]");
        resumen.setLaboratoriosDetalleJson("[]");
        resumen.setHonorariosDetalleJson("[{\"doctorNombre\":\"Honorario ficticio\",\"origen\":\"MANUAL\",\"monto\":225}]");
        resumen.setTotalFarmacia(new BigDecimal("5.00"));
        resumen.setTotalHonorarios(new BigDecimal("225.00"));
        resumen.setTotalGeneral(new BigDecimal("230.00"));
        when(resumenRepo.findForUpdateByResumenUuid("resumen-enfermeria")).thenReturn(Optional.of(resumen));
        return resumen;
    }

    private InventarioEnfermeriaItem prepararStockEnfermeria(int stock) {
        medicamento.setTipoFarmacia(TipoFarmacia.ENFERMERIA);
        var item = new InventarioEnfermeriaItem(medicamento, stock);
        when(medicamentoRepo.findForUpdateByIdAndClinicaId(33L, 7L)).thenReturn(Optional.of(medicamento));
        when(enfermeriaRepo.findForUpdateByMedicamentoId(33L)).thenReturn(Optional.of(item));
        return item;
    }

    private Solicitud solicitudEnfermeria(int cantidad, int honorario) {
        return new Solicitud(0L, List.of(new CambioLinea("FARMACIA:0", cantidad),
                new CambioLinea("HONORARIOS:0", honorario)), List.of(), "admin2", "secreto123");
    }

    private void prepararVentaBloqueada() {
        when(ventaRepo.findForUpdateWithDetailsById(55L)).thenReturn(Optional.of(venta));
        lenient().when(medicamentoRepo.findForUpdateByIdAndClinicaId(33L, 7L)).thenReturn(Optional.of(medicamento));
        lenient().when(cajaRepo.findById(44L)).thenReturn(Optional.of(caja));
    }

    private Usuario usuario(Long id, String username, String nombre, String rol, Clinica clinica, String password) {
        Usuario u = new Usuario();
        ReflectionTestUtils.setField(u, "id", id);
        u.setUsername(username);
        u.setNombreCompleto(nombre);
        u.setRol(rol);
        u.setClinica(clinica);
        u.setModulosHabilitados(java.util.Set.of(ModuloSistema.FARMACIA, ModuloSistema.HISTORIAL_FINANCIERO));
        u.setActivo(true);
        u.setPassword(new BCryptPasswordEncoder().encode(password));
        return u;
    }
}
