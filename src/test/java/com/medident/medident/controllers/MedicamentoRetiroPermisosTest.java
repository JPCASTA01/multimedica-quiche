package com.medident.medident.controllers;

import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import com.medident.medident.services.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.util.Optional;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MedicamentoRetiroPermisosTest {
    final MedicamentoRepository meds = mock(MedicamentoRepository.class);
    final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    final InventarioPadreHijoService retiro = mock(InventarioPadreHijoService.class);
    final MedicamentoController controller = new MedicamentoController(meds, mock(ProveedorRepository.class), usuarios,
            mock(AlertaStockDescartadaRepository.class), retiro, mock(InventarioRequerimientoService.class), mock(InventarioHistorialService.class));
    final UserDetails principal = User.withUsername("operador").password("unused").authorities("MOD_INV_FARMACIA_PUBLICA").build();
    Usuario operador;
    Medicamento medicamento;

    @BeforeEach void setup() {
        var clinica = new Clinica(); ReflectionTestUtils.setField(clinica, "id", 7L);
        operador = new Usuario(); operador.setUsername("operador"); operador.setRol("SECRETARIA"); operador.setClinica(clinica);
        operador.setModulosHabilitados(Set.of(ModuloSistema.INV_FARMACIA_PUBLICA));
        medicamento = new Medicamento(); ReflectionTestUtils.setField(medicamento, "id", 20L);
        medicamento.setClinica(clinica); medicamento.setTipoFarmacia(TipoFarmacia.INTERNA);
        when(usuarios.findByUsername("operador")).thenReturn(Optional.of(operador));
        when(meds.findByIdAndClinica_Id(20L, 7L)).thenReturn(Optional.of(medicamento));
    }

    @Test void permisoPublicoNoPermiteRetirarInternaAunqueSeFalseeElTipo() {
        assertThatThrownBy(() -> controller.eliminar(20L, TipoFarmacia.PUBLICO, principal, new RedirectAttributesModelMap()))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(retiro);
    }

    @Test void permisoCorrectoPermiteLaBajaLogica() {
        operador.setModulosHabilitados(Set.of(ModuloSistema.INV_FARMACIA_INTERNA));
        assertThat(controller.eliminar(20L, TipoFarmacia.INTERNA, principal, new RedirectAttributesModelMap())).contains("redirect:");
        verify(retiro).retirarMedicamento(7L, 20L);
        verify(meds, never()).delete(any());
    }

    @Test void administradorPuedeRetirar() {
        operador.setRol("ADMIN");
        controller.eliminar(20L, TipoFarmacia.INTERNA, principal, new RedirectAttributesModelMap());
        verify(retiro).retirarMedicamento(7L, 20L);
    }

    @Test void editarOtroInventarioTampocoPermiteReactivarOAlterarStock() {
        assertThatThrownBy(() -> controller.actualizar(null, 20L, new Medicamento(), null, TipoFarmacia.PUBLICO, principal))
                .isInstanceOf(AccessDeniedException.class);
        verify(meds, never()).save(any());
    }

    @Test void cambiarDeTipoRequierePermisoDelDestino() {
        operador.setModulosHabilitados(Set.of(ModuloSistema.INV_FARMACIA_INTERNA));
        assertThatThrownBy(() -> controller.actualizar(null, 20L, new Medicamento(), null, TipoFarmacia.PUBLICO, principal))
                .isInstanceOf(AccessDeniedException.class);
        verify(meds, never()).save(any());
    }
}
