package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class StockAlertasCargaTest {
    @Test
    void elIndicadorSeDetieneEnLaPrimeraCoincidenciaSinMaterializarListas() {
        var usuarios = mock(UsuarioRepository.class);
        var medicamentos = mock(MedicamentoRepository.class);
        var enfermeria = mock(InventarioEnfermeriaItemRepository.class);
        var sala = mock(InventarioSalaOperacionesRepository.class);
        var hijos = mock(InventarioFisicoHijoItemRepository.class);
        var descartes = mock(AlertaStockDescartadaRepository.class);
        var advice = new GlobalUserModelAdvice(usuarios, medicamentos, enfermeria, sala, hijos,
                null, null, descartes, null);
        var usuario = mock(Usuario.class);
        var clinica = mock(Clinica.class);
        when(clinica.getId()).thenReturn(7L);
        when(usuario.getClinica()).thenReturn(clinica);
        when(usuarios.findByUsername("usuario")).thenReturn(Optional.of(usuario));
        when(medicamentos.buscarPrimeraAlertaVisible(eq(7L), any(), any(), any())).thenReturn(List.of(1L));
        var auth = new TestingAuthenticationToken("usuario", null);
        var request = new MockHttpServletRequest("GET", "/inicio");

        assertEquals(1, advice.alertasStockCount(auth, request));
        assertEquals(List.of(), advice.alertasStock(auth, request));
        assertEquals(List.of(), advice.alertasStockAccionesMasivas(auth, request));
        verify(medicamentos).buscarPrimeraAlertaVisible(eq(7L), any(), any(),
                eq(org.springframework.data.domain.PageRequest.of(0, 1)));
        verifyNoMoreInteractions(medicamentos);
        verifyNoInteractions(enfermeria, sala, hijos, descartes);
    }
}
