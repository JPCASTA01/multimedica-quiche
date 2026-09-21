package com.medident.medident.controllers;

import com.medident.medident.model.TipoFarmacia;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class MedicamentoControllerEnfermeriaSupportTest {

    @Test
    void resuelveTitulosYRutasPropiasParaEnfermeria() throws Exception {
        MedicamentoController controller = new MedicamentoController(null, null, null, null, null, null, null);

        assertThat(invokeStringMethod(controller, "tituloPorTipo", TipoFarmacia.ENFERMERIA))
                .isEqualTo("Inventario de Enfermería");
        assertThat(invokeStringMethod(controller, "redirectPorTipo", TipoFarmacia.ENFERMERIA))
                .isEqualTo("redirect:/medicamentos/enfermeria");
        assertThat(invokeStringMethod(controller, "expectedFileName", TipoFarmacia.ENFERMERIA))
                .isEqualTo("plantilla_inventario_enfermeria.xlsx");
    }

    private String invokeStringMethod(MedicamentoController controller,
                                      String methodName,
                                      TipoFarmacia tipoFarmacia) throws Exception {
        Method method = MedicamentoController.class.getDeclaredMethod(methodName, TipoFarmacia.class);
        method.setAccessible(true);
        return (String) method.invoke(controller, tipoFarmacia);
    }
}
