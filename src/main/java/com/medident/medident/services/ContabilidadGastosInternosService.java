package com.medident.medident.services;

import com.medident.medident.model.ContabilidadGastoInternoCategoria;
import com.medident.medident.model.ContabilidadGastoInternoItem;
import com.medident.medident.repositories.ContabilidadGastoInternoCategoriaRepository;
import com.medident.medident.repositories.ContabilidadGastoInternoItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class ContabilidadGastosInternosService {

    private static final List<String> CATEGORIAS_BASE = List.of("Servicio", "Varios", "Medicamentos", "Alimentos");
    private static final Map<String, String> METODOS_PERMITIDOS = Map.of(
            "EFECTIVO", "Efectivo",
            "TARJETA", "Tarjeta",
            "TRANSFERENCIA", "Transferencia"
    );
    private static final Map<String, String> COMPROBANTES_PERMITIDOS = Map.of(
            "FACTURA", "Factura",
            "RECIBO", "Recibo"
    );

    private final ContabilidadGastoInternoItemRepository itemRepository;
    private final ContabilidadGastoInternoCategoriaRepository categoriaRepository;

    public ContabilidadGastosInternosService(
            ContabilidadGastoInternoItemRepository itemRepository,
            ContabilidadGastoInternoCategoriaRepository categoriaRepository
    ) {
        this.itemRepository = itemRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional
    public ReporteGastosInternosResultado generarReporte(YearMonth mes) {
        ensureCategoriasBase();

        YearMonth mesNormalizado = mes == null ? YearMonth.now() : mes;
        LocalDate hoy = LocalDate.now();
        LocalDate desde = mesNormalizado.atDay(1);
        LocalDate hasta = mesNormalizado.equals(YearMonth.from(hoy)) ? hoy : mesNormalizado.atEndOfMonth();
        if (hasta.isBefore(desde)) {
            hasta = desde;
        }

        LocalDateTime desdeDt = desde.atStartOfDay();
        LocalDateTime hastaDt = hasta.plusDays(1).atStartOfDay().minusNanos(1);
        List<ContabilidadGastoInternoItem> items = itemRepository.findByFechaRegistroBetweenOrderByFechaRegistroDesc(desdeDt, hastaDt);

        List<ReporteGastosInternosFila> filas = new ArrayList<>();
        for (ContabilidadGastoInternoItem item : items) {
            if (item == null) {
                continue;
            }
            String categoriaNombre = item.getCategoria() == null ? "Sin categoria" : safe(item.getCategoria().getNombre());
            filas.add(new ReporteGastosInternosFila(
                    item.getId(),
                    item.getFechaRegistro(),
                    safe(item.getProveedor()),
                    normalizeKey(item.getMetodo()),
                    metodoLabel(item.getMetodo()),
                    normalizeKey(item.getTipoComprobante()),
                    comprobanteLabel(item.getTipoComprobante()),
                    item.getCategoria() == null ? null : item.getCategoria().getId(),
                    categoriaNombre,
                    safe(item.getDescripcion()),
                    nvl(item.getMonto())
            ));
        }

        Dashboard dashboard = construirDashboard(filas, mesNormalizado, desde, hasta);
        List<CategoriaDto> categorias = categoriaRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(c -> new CategoriaDto(c.getId(), c.getNombre()))
                .toList();

        return new ReporteGastosInternosResultado(
                filas,
                dashboard,
                mesNormalizado,
                desde,
                hasta,
                categorias
        );
    }

    @Transactional
    public RegistroCategoriaResultado registrarCategoria(String nombre) {
        ensureCategoriasBase();
        String limpio = clean(nombre);
        if (limpio == null) {
            return new RegistroCategoriaResultado(false, "Ingresa un nombre de categoria valido.");
        }
        if (categoriaRepository.findByNombreIgnoreCase(limpio).isPresent()) {
            return new RegistroCategoriaResultado(false, "La categoria ya existe.");
        }
        ContabilidadGastoInternoCategoria categoria = new ContabilidadGastoInternoCategoria();
        categoria.setNombre(limpio);
        categoriaRepository.save(categoria);
        return new RegistroCategoriaResultado(true, "Categoria agregada.");
    }

    @Transactional
    public RegistroItemResultado registrarItem(
            String proveedor,
            String metodo,
            String tipoComprobante,
            Long categoriaId,
            String descripcion,
            BigDecimal monto
    ) {
        ensureCategoriasBase();
        String proveedorLimpio = clean(proveedor);
        if (proveedorLimpio == null) {
            return new RegistroItemResultado(false, "Proveedor es obligatorio.");
        }

        String metodoNorm = normalizeKey(metodo);
        if (!METODOS_PERMITIDOS.containsKey(metodoNorm)) {
            return new RegistroItemResultado(false, "Metodo de pago invalido.");
        }

        String comprobanteNorm = normalizeKey(tipoComprobante);
        if (!COMPROBANTES_PERMITIDOS.containsKey(comprobanteNorm)) {
            return new RegistroItemResultado(false, "Tipo Factura/Recibo invalido.");
        }

        if (categoriaId == null) {
            return new RegistroItemResultado(false, "Debes seleccionar una categoria.");
        }
        ContabilidadGastoInternoCategoria categoria = categoriaRepository.findById(categoriaId).orElse(null);
        if (categoria == null) {
            return new RegistroItemResultado(false, "Categoria no encontrada.");
        }

        BigDecimal montoSeguro = nvl(monto);
        if (montoSeguro.compareTo(BigDecimal.ZERO) <= 0) {
            return new RegistroItemResultado(false, "El monto debe ser mayor a cero.");
        }

        ContabilidadGastoInternoItem item = new ContabilidadGastoInternoItem();
        item.setProveedor(proveedorLimpio);
        item.setMetodo(metodoNorm);
        item.setTipoComprobante(comprobanteNorm);
        item.setCategoria(categoria);
        item.setDescripcion(clean(descripcion));
        item.setMonto(montoSeguro.setScale(2, RoundingMode.HALF_UP));
        item.setFechaRegistro(LocalDateTime.now());
        itemRepository.save(item);

        return new RegistroItemResultado(true, "Item registrado correctamente.");
    }

    @Transactional
    public RegistroItemResultado editarItem(
            Long itemId,
            String proveedor,
            String metodo,
            String tipoComprobante,
            Long categoriaId,
            String descripcion,
            BigDecimal monto
    ) {
        if (itemId == null) {
            return new RegistroItemResultado(false, "Item no valido.");
        }
        ContabilidadGastoInternoItem item = itemRepository.findById(itemId).orElse(null);
        if (item == null) {
            return new RegistroItemResultado(false, "Item no encontrado.");
        }

        String proveedorLimpio = clean(proveedor);
        if (proveedorLimpio == null) {
            return new RegistroItemResultado(false, "Proveedor es obligatorio.");
        }

        String metodoNorm = normalizeKey(metodo);
        if (!METODOS_PERMITIDOS.containsKey(metodoNorm)) {
            return new RegistroItemResultado(false, "Metodo de pago invalido.");
        }

        String comprobanteNorm = normalizeKey(tipoComprobante);
        if (!COMPROBANTES_PERMITIDOS.containsKey(comprobanteNorm)) {
            return new RegistroItemResultado(false, "Tipo Factura/Recibo invalido.");
        }

        if (categoriaId == null) {
            return new RegistroItemResultado(false, "Debes seleccionar una categoria.");
        }
        ContabilidadGastoInternoCategoria categoria = categoriaRepository.findById(categoriaId).orElse(null);
        if (categoria == null) {
            return new RegistroItemResultado(false, "Categoria no encontrada.");
        }

        BigDecimal montoSeguro = nvl(monto);
        if (montoSeguro.compareTo(BigDecimal.ZERO) <= 0) {
            return new RegistroItemResultado(false, "El monto debe ser mayor a cero.");
        }

        item.setProveedor(proveedorLimpio);
        item.setMetodo(metodoNorm);
        item.setTipoComprobante(comprobanteNorm);
        item.setCategoria(categoria);
        item.setDescripcion(clean(descripcion));
        item.setMonto(montoSeguro.setScale(2, RoundingMode.HALF_UP));
        itemRepository.save(item);
        return new RegistroItemResultado(true, "Item actualizado correctamente.");
    }

    @Transactional
    public RegistroItemResultado eliminarItem(Long itemId) {
        if (itemId == null) {
            return new RegistroItemResultado(false, "Item no valido.");
        }
        if (!itemRepository.existsById(itemId)) {
            return new RegistroItemResultado(false, "Item no encontrado.");
        }
        itemRepository.deleteById(itemId);
        return new RegistroItemResultado(true, "Item eliminado correctamente.");
    }

    public List<OpcionCatalogo> metodosCatalogo() {
        return METODOS_PERMITIDOS.entrySet()
                .stream()
                .map(e -> new OpcionCatalogo(e.getKey(), e.getValue()))
                .toList();
    }

    public List<OpcionCatalogo> comprobantesCatalogo() {
        return COMPROBANTES_PERMITIDOS.entrySet()
                .stream()
                .map(e -> new OpcionCatalogo(e.getKey(), e.getValue()))
                .toList();
    }

    @Transactional
    public List<CategoriaDto> categoriasDisponibles() {
        ensureCategoriasBase();
        return categoriaRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(c -> new CategoriaDto(c.getId(), c.getNombre()))
                .toList();
    }

    @Transactional
    public ImportacionResultado importarPlantilla(InputStream inputStream) throws IOException {
        ensureCategoriasBase();
        int importados = 0;
        int errores = 0;
        List<String> detalle = new ArrayList<>();
        DataFormatter formatter = new DataFormatter(Locale.ROOT);

        try (XSSFWorkbook workbook = new XSSFWorkbook(inputStream)) {
            XSSFSheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            if (sheet == null) {
                return new ImportacionResultado(0, 1, List.of("Plantilla vacia o invalida."));
            }

            int ultimaFila = sheet.getLastRowNum();
            for (int i = 1; i <= ultimaFila; i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                String proveedor = readCellText(row, 0, formatter);
                String metodo = readCellText(row, 1, formatter);
                String fr = readCellText(row, 2, formatter);
                String categoriaNombre = readCellText(row, 3, formatter);
                String descripcion = readCellText(row, 4, formatter);
                String montoRaw = readCellText(row, 5, formatter);

                if (isBlank(proveedor) && isBlank(metodo) && isBlank(fr) && isBlank(categoriaNombre) && isBlank(descripcion) && isBlank(montoRaw)) {
                    continue;
                }

                Long categoriaId = resolveCategoriaId(categoriaNombre);
                BigDecimal monto = parseImportedMoney(montoRaw);
                RegistroItemResultado resultado = registrarItem(
                        proveedor,
                        metodo,
                        fr,
                        categoriaId,
                        descripcion,
                        monto
                );
                if (resultado.ok()) {
                    importados++;
                } else {
                    errores++;
                    if (detalle.size() < 10) {
                        detalle.add("Fila " + (i + 1) + ": " + resultado.mensaje());
                    }
                }
            }
        }
        return new ImportacionResultado(importados, errores, detalle);
    }

    private Dashboard construirDashboard(List<ReporteGastosInternosFila> filas, YearMonth mes, LocalDate desde, LocalDate hasta) {
        BigDecimal totalGasto = BigDecimal.ZERO;
        Set<String> proveedoresUnicos = new java.util.HashSet<>();
        Map<LocalDate, BigDecimal> gastosPorDia = new TreeMap<>();
        Map<String, BigDecimal> gastosPorCategoria = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int pagosEfectivo = 0;
        int pagosTarjeta = 0;
        int pagosTransferencia = 0;

        for (ReporteGastosInternosFila fila : filas) {
            if (fila == null) {
                continue;
            }
            totalGasto = totalGasto.add(nvl(fila.monto()));
            if (!safe(fila.proveedor()).isBlank()) {
                proveedoresUnicos.add(fila.proveedor().trim().toUpperCase(Locale.ROOT));
            }
            if (fila.fechaRegistro() != null) {
                gastosPorDia.merge(fila.fechaRegistro().toLocalDate(), nvl(fila.monto()), BigDecimal::add);
            }
            gastosPorCategoria.merge(safe(fila.categoria()), nvl(fila.monto()), BigDecimal::add);
            switch (normalizeKey(fila.metodo())) {
                case "EFECTIVO" -> pagosEfectivo++;
                case "TARJETA" -> pagosTarjeta++;
                case "TRANSFERENCIA" -> pagosTransferencia++;
                default -> {
                }
            }
        }

        int diasGrafica = Math.max(1, hasta.getDayOfMonth());
        BigDecimal maxDia = BigDecimal.ZERO;
        List<SerieDiaria> serie = new ArrayList<>();
        for (int d = 1; d <= diasGrafica; d++) {
            LocalDate fecha = mes.atDay(d);
            BigDecimal monto = gastosPorDia.getOrDefault(fecha, BigDecimal.ZERO);
            if (monto.compareTo(maxDia) > 0) {
                maxDia = monto;
            }
            serie.add(new SerieDiaria(d, monto));
        }

        List<SerieDiaria> serieEscalada = new ArrayList<>();
        for (SerieDiaria punto : serie) {
            int altura = maxDia.compareTo(BigDecimal.ZERO) <= 0
                    ? 12
                    : punto.monto().multiply(BigDecimal.valueOf(100))
                    .divide(maxDia, 0, RoundingMode.HALF_UP)
                    .intValue();
            int alturaPx = Math.max(12, Math.min(150, (int) Math.round((altura / 100.0) * 150.0)));
            alturaPx = punto.monto().compareTo(BigDecimal.ZERO) > 0 ? Math.max(18, alturaPx) : 12;
            serieEscalada.add(new SerieDiaria(punto.dia(), punto.monto(), alturaPx));
        }

        List<RubroBarra> rubros = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : gastosPorCategoria.entrySet()) {
            rubros.add(new RubroBarra(entry.getKey(), nvl(entry.getValue())));
        }
        BigDecimal maxRubro = rubros.stream().map(RubroBarra::monto).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        List<RubroBarra> rubrosEscalados = rubros.stream().map(r -> {
            int porcentaje = maxRubro.compareTo(BigDecimal.ZERO) <= 0
                    ? 0
                    : r.monto().multiply(BigDecimal.valueOf(100))
                    .divide(maxRubro, 0, RoundingMode.HALF_UP)
                    .intValue();
            return new RubroBarra(r.nombre(), r.monto(), Math.max(0, Math.min(100, porcentaje)));
        }).toList();

        BigDecimal ticketPromedio = filas.isEmpty()
                ? BigDecimal.ZERO
                : totalGasto.divide(BigDecimal.valueOf(filas.size()), 2, RoundingMode.HALF_UP);

        String tituloPeriodo = mes.getMonth().getDisplayName(TextStyle.FULL, new Locale("es", "GT"))
                + " " + mes.getYear();
        tituloPeriodo = tituloPeriodo.substring(0, 1).toUpperCase(Locale.ROOT) + tituloPeriodo.substring(1);

        return new Dashboard(
                tituloPeriodo,
                totalGasto,
                filas.size(),
                proveedoresUnicos.size(),
                ticketPromedio,
                pagosEfectivo,
                pagosTarjeta,
                pagosTransferencia,
                serieEscalada,
                rubrosEscalados
        );
    }

    private void ensureCategoriasBase() {
        for (String base : CATEGORIAS_BASE) {
            if (categoriaRepository.findByNombreIgnoreCase(base).isEmpty()) {
                ContabilidadGastoInternoCategoria categoria = new ContabilidadGastoInternoCategoria();
                categoria.setNombre(base);
                categoriaRepository.save(categoria);
            }
        }
    }

    private String metodoLabel(String key) {
        return METODOS_PERMITIDOS.getOrDefault(normalizeKey(key), safe(key));
    }

    private String comprobanteLabel(String key) {
        return COMPROBANTES_PERMITIDOS.getOrDefault(normalizeKey(key), safe(key));
    }

    private String normalizeKey(String value) {
        return safe(value).trim().toUpperCase(Locale.ROOT);
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String readCellText(Row row, int idx, DataFormatter formatter) {
        if (row == null || row.getCell(idx) == null) {
            return "";
        }
        if (row.getCell(idx).getCellType() == CellType.BLANK) {
            return "";
        }
        String out = formatter.formatCellValue(row.getCell(idx));
        return out == null ? "" : out.trim();
    }

    private Long resolveCategoriaId(String categoriaNombre) {
        String cleanName = clean(categoriaNombre);
        if (cleanName == null) {
            return null;
        }
        return categoriaRepository.findByNombreIgnoreCase(cleanName)
                .map(ContabilidadGastoInternoCategoria::getId)
                .orElse(null);
    }

    private BigDecimal parseImportedMoney(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        String normalized = raw.replace(",", "").trim();
        try {
            return new BigDecimal(normalized);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    public record OpcionCatalogo(String value, String label) {}

    public record CategoriaDto(Long id, String nombre) {}

    public record SerieDiaria(int dia, BigDecimal monto, int porcentajeAltura) {
        public SerieDiaria(int dia, BigDecimal monto) {
            this(dia, monto, 0);
        }
    }

    public record RubroBarra(String nombre, BigDecimal monto, int porcentaje) {
        public RubroBarra(String nombre, BigDecimal monto) {
            this(nombre, monto, 0);
        }
    }

    public record Dashboard(
            String tituloPeriodo,
            BigDecimal totalGasto,
            int registros,
            int proveedoresUnicos,
            BigDecimal ticketPromedio,
            int pagosEfectivo,
            int pagosTarjeta,
            int pagosTransferencia,
            List<SerieDiaria> gastosPorDia,
            List<RubroBarra> rubros
    ) {}

    public record ReporteGastosInternosFila(
            Long id,
            LocalDateTime fechaRegistro,
            String proveedor,
            String metodoKey,
            String metodo,
            String tipoComprobanteKey,
            String tipoComprobante,
            Long categoriaId,
            String categoria,
            String descripcion,
            BigDecimal monto
    ) {}

    public record ReporteGastosInternosResultado(
            List<ReporteGastosInternosFila> filas,
            Dashboard dashboard,
            YearMonth mes,
            LocalDate desde,
            LocalDate hasta,
            List<CategoriaDto> categorias
    ) {}

    public record RegistroItemResultado(boolean ok, String mensaje) {}

    public record RegistroCategoriaResultado(boolean ok, String mensaje) {}

    public record ImportacionResultado(int importados, int errores, List<String> detalleErrores) {}
}
