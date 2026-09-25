package com.medident.medident.controllers;

import com.medident.medident.model.EmHabitacion;
import com.medident.medident.services.AuditTrailService;
import com.medident.medident.services.EmergenciaEncamamientoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmergenciaEncamamientoControllerTest {
    @Mock EmergenciaEncamamientoService encamamiento;
    @Mock AuditTrailService audit;
    @InjectMocks EmergenciaHabitacionesController controller;

    @Test
    void conservaAbonosConTipoCompatibleGmEInvalidaResumenes() {
        EmHabitacion origen = new EmHabitacion();
        origen.setId(1L);
        origen.setPacienteNombre("Paciente prueba");
        when(audit.cambioSimple(anyString(), anyString(), any(), any(), anyString())).thenCallRealMethod();
        when(encamamiento.trasladar(1L, 2L)).thenReturn(origen);
        MockHttpSession session = sesionConAbono();
        String result = controller.encamamiento(1L,2L,session,new RedirectAttributesModelMap());
        assertThat(result).isEqualTo("redirect:/emergencia");
        List<?> pagos = (List<?>) session.getAttribute("gm_pagos_2");
        assertThat(pagos).hasSize(1);
        GastosMedicosHabitacionesController.PagoParcial pago =
                (GastosMedicosHabitacionesController.PagoParcial) pagos.get(0);
        assertThat(pago.getId()).isEqualTo("abono-1");
        assertThat(pago.getMonto()).isEqualByComparingTo("100");
        assertThat(pago.getFechaEpoch()).isEqualTo(12345L);
        assertThat(session.getAttribute("em_pagos_1")).isNull();
        assertThat(session.getAttribute("em_resumen_1")).isNull();
        assertThat(session.getAttribute("gm_resumen_2")).isNull();
    }

    @Test
    void falloDeTrasladoConservaAbonosEnOrigen() {
        when(encamamiento.trasladar(1L,2L)).thenThrow(new IllegalStateException("Fallo simulado"));
        MockHttpSession session = sesionConAbono();
        String result = controller.encamamiento(1L,2L,session,new RedirectAttributesModelMap());
        assertThat(result).isEqualTo("redirect:/emergencia/1");
        assertThat((List<?>)session.getAttribute("em_pagos_1")).hasSize(1);
        assertThat(session.getAttribute("em_resumen_1")).isEqualTo("resumen em");
        assertThat(session.getAttribute("gm_pagos_2")).isNull();
    }

    private MockHttpSession sesionConAbono() {
        MockHttpSession session = new MockHttpSession();
        EmergenciaHabitacionesController.PagoParcial pago = new EmergenciaHabitacionesController.PagoParcial();
        pago.id = "abono-1";
        pago.monto = new BigDecimal("100");
        pago.fechaEpoch = 12345L;
        session.setAttribute("em_pagos_1",List.of(pago));
        session.setAttribute("em_resumen_1","resumen em");
        session.setAttribute("gm_resumen_2","resumen gm viejo");
        return session;
    }
}
