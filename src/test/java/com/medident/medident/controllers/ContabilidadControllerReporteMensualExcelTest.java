package com.medident.medident.controllers;

import com.medident.medident.services.ContabilidadReporteMensualService;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContabilidadControllerReporteMensualExcelTest {

    @Test
    void exportaWorkbookEjecutivoConHojasSubtotalesYColumnasDerivadas() throws Exception {
        ContabilidadReporteMensualService reporteService = mock(ContabilidadReporteMensualService.class);
        ContabilidadController controller = new ContabilidadController(
                null, null, null, null, reporteService, null, null, null
        );

        YearMonth mes = YearMonth.of(2026, 4);
        List<ContabilidadReporteMensualService.ReporteMensualFila> filas = List.of(
                new ContabilidadReporteMensualService.ReporteMensualFila(
                        "r1",
                        LocalDateTime.of(2026, 4, 30, 14, 12),
                        "gastos-medicos",
                        "Habitación No.1",
                        "Olga Caal Caal",
                        "Embarazo gemelar 32 semanas por FUR",
                        "EFECTIVO",
                        "",
                        new BigDecimal("1620.00"),
                        new BigDecimal("7295.00"),
                        new BigDecimal("115.00"),
                        new BigDecimal("970.00"),
                        BigDecimal.ZERO,
                        new BigDecimal("10000.00"),
                        ContabilidadReporteMensualService.TipoAtencion.CIRUGIA,
                        List.of(
                                new ContabilidadReporteMensualService.HonorarioDetalle("Dr. MARCO AARON XUYA", "GINECOLOGO", "BASE_DOCTORES", new BigDecimal("4845.00")),
                                new ContabilidadReporteMensualService.HonorarioDetalle("ROSELIA PEREZ", "TECNICO ANESTESIA", "BASE_DOCTORES", new BigDecimal("500.00"))
                        )
                ),
                new ContabilidadReporteMensualService.ReporteMensualFila(
                        "r2",
                        LocalDateTime.of(2026, 4, 29, 16, 55),
                        "gastos-medicos",
                        "Habitación No.4",
                        "ELENA RAYMUNDO",
                        "CONSULTA",
                        "EFECTIVO",
                        "",
                        new BigDecimal("50.00"),
                        new BigDecimal("200.00"),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        new BigDecimal("250.00"),
                        ContabilidadReporteMensualService.TipoAtencion.CONSULTA,
                        List.of(
                                new ContabilidadReporteMensualService.HonorarioDetalle("Dr. SUCELY TIPAZ", "PEDIATRA", "BASE_DOCTORES", new BigDecimal("200.00"))
                        )
                )
        );
        ContabilidadReporteMensualService.Dashboard dashboard = new ContabilidadReporteMensualService.Dashboard(
                "Abril 2026",
                new BigDecimal("10250.00"),
                2,
                2,
                new BigDecimal("5125.00"),
                1,
                1,
                0,
                0,
                2,
                List.of(),
                List.of(
                        new ContabilidadReporteMensualService.RubroBarra("Hospitalización", new BigDecimal("1670.00")),
                        new ContabilidadReporteMensualService.RubroBarra("Honorarios cobrados", new BigDecimal("7495.00")),
                        new ContabilidadReporteMensualService.RubroBarra("Laboratorios", new BigDecimal("115.00")),
                        new ContabilidadReporteMensualService.RubroBarra("Farmacia Global", new BigDecimal("970.00")),
                        new ContabilidadReporteMensualService.RubroBarra("Farmacia Público", BigDecimal.ZERO)
                )
        );
        ContabilidadReporteMensualService.ReporteMensualResultado resultado =
                new ContabilidadReporteMensualService.ReporteMensualResultado(
                        filas,
                        dashboard,
                        mes,
                        LocalDate.of(2026, 4, 1),
                        LocalDate.of(2026, 4, 30),
                        "gastos-medicos",
                        "",
                        ""
                );

        when(reporteService.generarReporte(eq(mes), eq("gastos-medicos"), isNull(), isNull()))
                .thenReturn(resultado);

        ResponseEntity<byte[]> response = controller.exportarReporteMensualExcel(
                "2026-04", 2026, 4, "gastos-medicos",
                null, null, null, null, null, null, null, null, null, null, null, null
        );

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(response.getBody()))) {
            assertThat(workbook.getSheetName(0)).isEqualTo("Dashboard");
            assertThat(workbook.getSheetName(1)).isEqualTo("Ingresos por origen");
            assertThat(workbook.getSheetName(2)).isEqualTo("Honorarios por pagar");
            assertThat(workbook.getSheetName(3)).isEqualTo("Detalle pacientes");
            assertThat(workbook.getSheetName(4)).isEqualTo("Detalle honorarios");

            var dashboardSheet = workbook.getSheet("Dashboard");
            assertThat(dashboardSheet.getRow(0).getCell(2).getStringCellValue()).contains("Reporte Mensual");
            assertThat(dashboardSheet.getRow(5).getCell(0).getStringCellValue()).isEqualTo("Total cobrado");
            assertThat(dashboardSheet.getRow(5).getCell(1).getNumericCellValue()).isEqualTo(10250.0d);
            assertThat(dashboardSheet.getRow(5).getCell(2).getStringCellValue()).isEqualTo("Honorarios por pagar");
            assertThat(dashboardSheet.getRow(5).getCell(4).getStringCellValue()).isEqualTo("Neto para clínica");

            var ingresosSheet = workbook.getSheet("Ingresos por origen");
            assertThat(ingresosSheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("Rubro");
            assertThat(ingresosSheet.getRow(8).getCell(0).getStringCellValue()).isEqualTo("TOTAL COBRADO");

            var honorariosSheet = workbook.getSheet("Honorarios por pagar");
            assertThat(honorariosSheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("Doctor / Destino");
            assertThat(honorariosSheet.getRow(6).getCell(0).getStringCellValue()).isEqualTo("TOTAL HONORARIOS");

            var detallePacientesSheet = workbook.getSheet("Detalle pacientes");
            assertThat(detallePacientesSheet.getRow(2).getCell(3).getStringCellValue()).isEqualTo("Tipo atención");
            assertThat(detallePacientesSheet.getRow(2).getCell(12).getStringCellValue()).isEqualTo("Honorarios por pagar");
            assertThat(detallePacientesSheet.getRow(2).getCell(13).getStringCellValue()).isEqualTo("Neto clínica");
            assertThat(detallePacientesSheet.getRow(3).getCell(13).getNumericCellValue()).isEqualTo(4655.0d);

            var detalleHonorariosSheet = workbook.getSheet("Detalle honorarios");
            assertThat(detalleHonorariosSheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("ID");
            assertThat(detalleHonorariosSheet.getRow(2).getCell(1).getStringCellValue()).isEqualTo("Fecha");
            assertThat(detalleHonorariosSheet.getRow(3).getCell(0).getNumericCellValue()).isEqualTo(1.0d);
            assertThat(detalleHonorariosSheet.getRow(3).getCell(1).getStringCellValue()).isEqualTo("30/04/2026 14:12");
            assertThat(detalleHonorariosSheet.getRow(3).getCell(2).getStringCellValue()).isEqualTo("Olga Caal Caal");
            assertThat(detalleHonorariosSheet.getRow(3).getCell(9).getStringCellValue()).isEqualTo("EFECTIVO");
            assertThat(detalleHonorariosSheet.getRow(4).getCell(0).getCellType().name()).isEqualTo("BLANK");
            assertThat(detalleHonorariosSheet.getRow(4).getCell(1).getCellType().name()).isEqualTo("BLANK");
            assertThat(detalleHonorariosSheet.getRow(4).getCell(2).getCellType().name()).isEqualTo("BLANK");
            assertThat(detalleHonorariosSheet.getRow(4).getCell(9).getCellType().name()).isEqualTo("BLANK");
            assertThat(detalleHonorariosSheet.getRow(4).getCell(5).getStringCellValue()).isEqualTo("ROSELIA PEREZ");
            assertThat(detalleHonorariosSheet.getRow(5).getCell(0).getNumericCellValue()).isEqualTo(2.0d);
            assertThat(detalleHonorariosSheet.getRow(5).getCell(2).getStringCellValue()).isEqualTo("ELENA RAYMUNDO");
            assertThat(detalleHonorariosSheet.getRow(6).getCell(7).getStringCellValue()).isEqualTo("TOTAL HONORARIOS");
        }
    }
}
