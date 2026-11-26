package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import java.util.Optional;

class AgendaTopbarCountTest {
    @Test
    void reutilizaCadaConteoSoloDuranteLaPeticion() {
        var citas = mock(CitaRepository.class);
        var cirugias = mock(CalProcedimientoRepository.class);
        var usuarios = mock(UsuarioRepository.class);
        var advice = new GlobalUserModelAdvice(usuarios, null, null, null, null, citas, cirugias, null, null);
        var auth = new TestingAuthenticationToken("usuario", null);
        var usuario = new Usuario();
        var clinica = mock(Clinica.class);
        when(clinica.getId()).thenReturn(7L);
        usuario.setClinica(clinica);
        when(usuarios.findByUsername("usuario")).thenReturn(Optional.of(usuario));
        when(citas.countByClinica_IdAndFechaHoraBetween(eq(7L), any(), any())).thenReturn(3L, 4L);
        when(cirugias.countByClinica_IdAndFechaHoraBetween(eq(7L), any(), any())).thenReturn(2L);

        var request = new MockHttpServletRequest();
        assertEquals(5, advice.agendaHoyCount(auth, request));
        assertEquals(3, advice.consultasHoyCount(auth, request));
        assertEquals(2, advice.cirugiasHoyCount(auth, request));
        verify(citas).countByClinica_IdAndFechaHoraBetween(eq(7L), any(), any());
        verify(cirugias).countByClinica_IdAndFechaHoraBetween(eq(7L), any(), any());
        assertEquals(6, advice.agendaHoyCount(auth, new MockHttpServletRequest()));
        assertEquals(java.util.List.of(), advice.alertasStock(auth, request));
        assertEquals(java.util.List.of(), advice.alertasStockAccionesMasivas(auth, request));
    }
}
