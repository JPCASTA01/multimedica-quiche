package com.medident.medident.controllers;

import com.medident.medident.dto.AuditoriaEventoRow;
import com.medident.medident.services.AuditTrailService;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuditoriaExcelMemoriaTest {
    @Test
    void conservaFilasYOrdenAlSuperarLaVentanaDeEscritura() throws Exception {
        var servicio = mock(AuditTrailService.class);
        var filas = new ArrayList<AuditoriaEventoRow>();
        for (int i = 0; i < 220; i++) {
            var fila = new AuditoriaEventoRow();
            fila.setUsuarioNombre("usuario-" + i);
            filas.add(fila);
        }
        when(servicio.buscar("usuario", null, null, null, null, null)).thenReturn(filas);
        var respuesta = new AuditoriaController(servicio, null)
                .exportarExcel("usuario", null, null, null, null, null);
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(respuesta.getBody()))) {
            var hoja = libro.getSheet("Auditoria");
            assertEquals(224, hoja.getLastRowNum());
            for (int i = 0; i < filas.size(); i++) {
                assertEquals("usuario-" + i, hoja.getRow(5 + i).getCell(1).getStringCellValue());
            }
        }
    }
}
