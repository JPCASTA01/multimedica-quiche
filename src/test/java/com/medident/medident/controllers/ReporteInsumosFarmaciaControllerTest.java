package com.medident.medident.controllers;

import com.medident.medident.services.ContabilidadReporteInsumosFarmaciaService;
import com.medident.medident.services.ContabilidadReporteInsumosFarmaciaService.*;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class ReporteInsumosFarmaciaControllerTest {
    final LocalDate day = LocalDate.of(2026, 9, 23);
    final ContabilidadReporteInsumosFarmaciaService service = mock(ContabilidadReporteInsumosFarmaciaService.class);
    final ContabilidadController controller = new ContabilidadController(null,null,null,service,null,null,null,null);

    void data() {
        var rows = List.of(row("ana", "Gasa", 2), row("bea", "Suero", 4), row("ana", "Jeringa", 1));
        when(service.generarReporte(any(), any())).thenReturn(new ReporteResultado(rows,day,day,new Dashboard(3,1,BigDecimal.valueOf(7))));
    }
    ReporteFila row(String user, String item, int quantity) {
        return new ReporteFila(day.atTime(12,30),"Gastos Médicos","Paciente de prueba","Habitación 1",
                "ENFERMERIA", item, BigDecimal.valueOf(quantity),user);
    }

    @Test void diaUnicoNormalizaFechasYRenderizaOpcionesCompletas() throws Exception {
        data();
        var model = new ExtendedModelMap();
        controller.reporteInsumosFarmacia("2026-09-23","2026-09-25",null,null,null,"[\"ana\"]",null,null,null,"dia",model);
        verify(service).generarReporte(day,day);
        assertThat(model.get("totalFiltrado")).isEqualTo(BigDecimal.valueOf(3));
        assertThat(model.get("excelUrl").toString()).contains("tf3=%5B%22ana%22%5D", "hasta=2026-09-23");
        try (var fixture = new TemplateAssetRenderingTest.Fixture()) {
            fixture.context.setVariables(model);
            String html = fixture.engine.process("contabilidad/reporte-insumos-farmacia",fixture.context);
            assertThat(html).contains("Usuario", "value=\"bea\"", "rifClearFilters", "rifFilterDialog").doesNotContain("<th>Módulo</th>");
        }
    }

    @Test void rangoInvertidoYHtmlConDatosParaRevisionVisual() throws Exception {
        data();
        var model = new ExtendedModelMap();
        controller.reporteInsumosFarmacia("2026-09-25","2026-09-23",null,null,null,null,null,null,null,"rango",model);
        verify(service).generarReporte(day, LocalDate.of(2026,9,25));
        try (var fixture = new TemplateAssetRenderingTest.Fixture()) {
            fixture.context.setVariables(model);
            String html = fixture.engine.process("contabilidad/reporte-insumos-farmacia",fixture.context);
            Path output = Path.of("target/reporte-insumos-qa/index.html");
            Files.createDirectories(output.getParent());
            Files.writeString(output,html);
        }
    }

    @Test void excelYPdfRespetanUsuariosSeleccionadosYOrdenColumnas() throws Exception {
        data();
        var excel=controller.exportarReporteInsumosFarmaciaExcel("2026-09-23","2026-09-23",null,null,null,"[\"ana\"]",null,null,null);
        assertThat(excel.getStatusCode().is2xxSuccessful()).isTrue();
        try(var book=new XSSFWorkbook(new ByteArrayInputStream(excel.getBody()))) {
            var sheet=book.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(3).getStringCellValue()).isEqualTo("Usuario");
            assertThat(sheet.getLastRowNum()).isEqualTo(3);
            assertThat(sheet.getRow(1).getCell(6).getNumericCellValue()).isEqualTo(3);
            assertThat(sheet.getRow(2).getCell(3).getStringCellValue()).isEqualTo("ana");
            assertThat(sheet.getRow(3).getCell(3).getStringCellValue()).isEqualTo("ana");
        }
        var pdf=controller.exportarReporteInsumosFarmaciaPdf("2026-09-23","2026-09-23",null,null,null,"[\"ana\"]",null,null,null);
        assertThat(pdf.getStatusCode().is2xxSuccessful()).isTrue();
        var reader=new PdfReader(pdf.getBody());
        try {
            String text=PdfTextExtractor.getTextFromPage(reader,1);
            assertThat(text).contains("Usuario", "ana", "Gasa", "Jeringa").doesNotContain("bea", "Suero");
        } finally { reader.close(); }
    }
}
