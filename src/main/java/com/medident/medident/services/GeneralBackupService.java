package com.medident.medident.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
public class GeneralBackupService {

    private static final String FORMAT_VERSION = "1.0";
    private static final DateTimeFormatter DATE_FOLDER_FORMAT = DateTimeFormatter.ofPattern("ddMMyyyy");
    private static final Pattern NAME_PATTERN = Pattern.compile("^BackupGeneral(\\d{8})No(\\d+)\\.zip$");
    private static final Set<String> PATIENT_BUNDLE_TABLES = Set.of(
            "pacientes",
            "historias_clinicas",
            "historiales_medicos",
            "imagenes_paciente",
            "recetas"
    );

    private static final List<String> MODULE_ORDER = List.of(
            "Pacientes",
            "Consultas",
            "Cirugias",
            "EmergenciaHabitaciones",
            "Inventarios",
            "Contabilidad",
            "DocumentosAdjuntos"
    );

    private static final Map<String, List<String>> MODULE_TABLES;

    static {
        Map<String, List<String>> tmp = new LinkedHashMap<>();
        tmp.put("Pacientes", List.of("pacientes", "historias_clinicas", "historiales_medicos", "imagenes_paciente", "recetas"));
        tmp.put("Consultas", List.of("citas"));
        tmp.put("Cirugias", List.of("cal_procedimiento", "cirugia_nota_entry", "cirugia_documento", "nota_operatoria_cuenta", "nota_operatoria_cuenta_entry", "nota_operatoria_cuenta_documento"));
        tmp.put("EmergenciaHabitaciones", List.of("gm_habitacion", "gm_habitacion_store", "gm_movimiento_cuenta", "gm_honorario_medico_item", "gm_gasto_farmacia_item", "gm_resumen_historico", "em_habitacion", "em_habitacion_store", "em_honorario_medico_item", "em_gasto_farmacia_item", "cm_habitacion_store", "cobro_cuenta_hospitalaria", "cobro_cuenta_hospitalaria_pago_detalle"));
        tmp.put("Inventarios", List.of("medicamentos", "inventario_enfermeria_items", "inventario_sala_operaciones", "insumos", "laboratorios", "proveedores", "venta_farmacia", "venta_farmacia_detalle", "venta_farmacia_pago_detalle", "caja_farmacia"));
        tmp.put("Contabilidad", List.of("contabilidad_gasto_interno_categoria", "contabilidad_gasto_interno_item", "nomina_pago_historial"));
        tmp.put("DocumentosAdjuntos", List.of("archivo_storage", "consentimientos_informados"));
        MODULE_TABLES = Collections.unmodifiableMap(tmp);
    }

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public GeneralBackupService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public BackupExecutionResult createGeneralBackupZip(Path archivesPath) throws IOException {
        Files.createDirectories(archivesPath);

        String backupNameBase = nextBackupNameBase(archivesPath);
        String zipFileName = backupNameBase + ".zip";
        Path zipPath = archivesPath.resolve(zipFileName);

        List<ManifestEntry> manifestEntries = new ArrayList<>();
        ObjectNode moduleSummary = objectMapper.createObjectNode();
        String rootFolder = backupNameBase + "/";

        try (OutputStream fos = Files.newOutputStream(zipPath);
             BufferedOutputStream bos = new BufferedOutputStream(fos);
             ZipOutputStream zos = new ZipOutputStream(bos, StandardCharsets.UTF_8)) {

            Map<String, List<Map<String, Object>>> rowsByTable = new LinkedHashMap<>();

            for (String module : MODULE_ORDER) {
                List<String> selectedTables = existingTables(MODULE_TABLES.getOrDefault(module, List.of()));
                int moduleRowCount = 0;
                int moduleFileCount = 0;

                for (String table : selectedTables) {
                    List<Map<String, Object>> rows = queryTable(table);
                    if (PATIENT_BUNDLE_TABLES.contains(table)) {
                        rowsByTable.put(table, rows);
                    }
                    moduleRowCount += rows.size();

                    String exportPath = rootFolder + module + "/tablas/" + table + ".json";
                    byte[] payload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(rows);
                    writeZipEntry(zos, exportPath, payload);
                    manifestEntries.add(new ManifestEntry(module, table, exportPath, rows.size(), sha256Hex(payload)));
                    moduleFileCount++;
                }

                ObjectNode moduleNode = moduleSummary.putObject(module);
                moduleNode.put("tables", selectedTables.size());
                moduleNode.put("rows", moduleRowCount);
                moduleNode.put("files", moduleFileCount);
            }

            exportPatientFolders(rootFolder, rowsByTable, zos, manifestEntries, moduleSummary);

            ObjectNode manifest = objectMapper.createObjectNode();
            manifest.put("formatVersion", FORMAT_VERSION);
            manifest.put("generatedAt", LocalDateTime.now().toString());
            manifest.put("backupName", backupNameBase);
            manifest.put("zipName", zipFileName);
            manifest.put("restoreMode", "COMPLETO");
            manifest.put("namingPolicy", "BackupGeneralddMMyyyyNoN.zip");
            manifest.put("modulesIncluded", String.join(",", MODULE_ORDER));
            manifest.set("moduleSummary", moduleSummary);

            ArrayNode entries = manifest.putArray("entries");
            for (ManifestEntry e : manifestEntries) {
                ObjectNode n = entries.addObject();
                n.put("module", e.module());
                n.put("table", e.table());
                n.put("path", e.path());
                n.put("rows", e.rows());
                n.put("sha256", e.sha256());
            }

            byte[] manifestPayload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest);
            writeZipEntry(zos, rootFolder + "manifest.json", manifestPayload);
        }

        return new BackupExecutionResult(zipFileName, zipPath, moduleSummary.toString());
    }

    @Transactional
    public RestoreResult restoreFromZip(Path zipFile) throws IOException {
        if (!Files.exists(zipFile) || !Files.isRegularFile(zipFile)) {
            throw new IOException("No existe el archivo ZIP seleccionado.");
        }

        Path tempDir = Files.createTempDirectory("backup-general-restore-");
        try {
            unzipSecure(zipFile, tempDir);

            Path manifestPath = findManifestPath(tempDir);
            if (manifestPath == null || !Files.exists(manifestPath)) {
                throw new IOException("ZIP inválido: no contiene manifest.json en la raíz del backup.");
            }

            JsonNode manifest = objectMapper.readTree(Files.readString(manifestPath, StandardCharsets.UTF_8));
            String version = manifest.path("formatVersion").asText("");
            if (!FORMAT_VERSION.equals(version)) {
                throw new IOException("Versión de manifest no compatible: " + version);
            }

            List<String> allTables = MODULE_TABLES.values().stream().flatMap(Collection::stream).distinct().toList();
            List<String> existing = existingTables(allTables);

            Map<String, List<Map<String, Object>>> payloadByTable = new LinkedHashMap<>();
            for (JsonNode entry : manifest.path("entries")) {
                String table = entry.path("table").asText("");
                String path = entry.path("path").asText("");
                if (table.isBlank() || path.isBlank() || !path.contains("/tablas/")) {
                    continue;
                }
                if (!existing.contains(table)) {
                    continue;
                }
                Path filePath = tempDir.resolve(path).normalize();
                if (!filePath.startsWith(tempDir) || !Files.exists(filePath)) {
                    continue;
                }
                List<Map<String, Object>> rows = objectMapper.readValue(filePath.toFile(), new TypeReference<>() {});
                payloadByTable.put(table, rows);
            }

            if (payloadByTable.isEmpty()) {
                throw new IOException("El backup no contiene tablas compatibles para restaurar.");
            }

            String truncateSql = payloadByTable.keySet().stream()
                    .sorted()
                    .map(this::quote)
                    .collect(Collectors.joining(", ", "TRUNCATE TABLE ", " RESTART IDENTITY CASCADE"));
            jdbcTemplate.execute(truncateSql);

            ObjectNode moduleResults = objectMapper.createObjectNode();

            for (Map.Entry<String, List<String>> moduleEntry : MODULE_TABLES.entrySet()) {
                String module = moduleEntry.getKey();
                int restoredRows = 0;
                int restoredTables = 0;

                for (String table : moduleEntry.getValue()) {
                    List<Map<String, Object>> rows = payloadByTable.get(table);
                    if (rows == null) {
                        continue;
                    }
                    restoredTables++;
                    restoredRows += insertRows(table, rows);
                }

                if (restoredTables > 0) {
                    ObjectNode node = moduleResults.putObject(module);
                    node.put("tables", restoredTables);
                    node.put("rows", restoredRows);
                    node.put("status", "OK");
                }
            }

            return new RestoreResult(moduleResults.toString());
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private void exportPatientFolders(String rootFolder,
                                      Map<String, List<Map<String, Object>>> rowsByTable,
                                      ZipOutputStream zos,
                                      List<ManifestEntry> manifestEntries,
                                      ObjectNode moduleSummary) throws IOException {

        List<Map<String, Object>> pacientes = rowsByTable.getOrDefault("pacientes", List.of());
        if (pacientes.isEmpty()) {
            return;
        }

        Map<Long, List<Map<String, Object>>> byHistoria = mapByLongKey(rowsByTable.getOrDefault("historias_clinicas", List.of()), "paciente_id");
        Map<Long, List<Map<String, Object>>> byHistorial = mapByLongKey(rowsByTable.getOrDefault("historiales_medicos", List.of()), "paciente_id");
        Map<Long, List<Map<String, Object>>> byImagenes = mapByLongKey(rowsByTable.getOrDefault("imagenes_paciente", List.of()), "paciente_id");
        Map<Long, List<Map<String, Object>>> byRecetas = mapByLongKey(rowsByTable.getOrDefault("recetas", List.of()), "paciente_id");

        int folderCount = 0;
        for (Map<String, Object> p : pacientes) {
            Long pacienteId = toLong(p.get("id"));
            if (pacienteId == null) {
                continue;
            }
            String nombres = Objects.toString(p.getOrDefault("nombres", "Paciente"), "Paciente");
            String apellidos = Objects.toString(p.getOrDefault("apellidos", ""), "");
            String stableId = Objects.toString(p.getOrDefault("dpi", "PAC-" + pacienteId), "PAC-" + pacienteId);
            String folderName = sanitizeFolderName((nombres + "_" + apellidos).trim()) + "__" + sanitizeFolderName(stableId);
            String base = rootFolder + "Pacientes/pacientes/" + folderName + "/";

            ObjectNode bundle = objectMapper.createObjectNode();
            bundle.set("paciente", objectMapper.valueToTree(p));
            bundle.set("historiaClinica", objectMapper.valueToTree(byHistoria.getOrDefault(pacienteId, List.of())));
            bundle.set("historialMedico", objectMapper.valueToTree(byHistorial.getOrDefault(pacienteId, List.of())));
            bundle.set("imagenes", objectMapper.valueToTree(byImagenes.getOrDefault(pacienteId, List.of())));
            bundle.set("recetas", objectMapper.valueToTree(byRecetas.getOrDefault(pacienteId, List.of())));

            byte[] payload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(bundle);
            String filePath = base + "paciente_bundle.json";
            writeZipEntry(zos, filePath, payload);
            manifestEntries.add(new ManifestEntry("Pacientes", "paciente_bundle", filePath, 1, sha256Hex(payload)));
            folderCount++;
        }

        ObjectNode patientNode = moduleSummary.with("Pacientes");
        patientNode.put("patientFolders", folderCount);
    }

    private Map<Long, List<Map<String, Object>>> mapByLongKey(List<Map<String, Object>> rows, String key) {
        Map<Long, List<Map<String, Object>>> out = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long id = toLong(row.get(key));
            if (id == null) {
                continue;
            }
            out.computeIfAbsent(id, ignore -> new ArrayList<>()).add(row);
        }
        return out;
    }

    private List<String> existingTables(List<String> requested) {
        Set<String> existing = new HashSet<>(jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE'",
                String.class
        ));
        return requested.stream().filter(existing::contains).distinct().toList();
    }

    private List<Map<String, Object>> queryTable(String table) {
        try {
            return jdbcTemplate.queryForList("SELECT * FROM " + quote(table));
        } catch (Exception ex) {
            return List.of();
        }
    }

    private int insertRows(String table, List<Map<String, Object>> rows) {
        if (rows.isEmpty()) {
            return 0;
        }

        List<String> allowedColumns = loadTableColumns(table);
        if (allowedColumns.isEmpty()) {
            return 0;
        }

        int inserted = 0;
        for (Map<String, Object> row : rows) {
            List<String> cols = allowedColumns.stream().filter(row::containsKey).toList();
            if (cols.isEmpty()) {
                continue;
            }
            String sql = "INSERT INTO " + quote(table) + " (" + cols.stream().map(this::quote).collect(Collectors.joining(",")) + ") VALUES (" + cols.stream().map(c -> "?").collect(Collectors.joining(",")) + ")";
            Object[] args = cols.stream().map(c -> normalizeValue(row.get(c))).toArray();
            jdbcTemplate.update(sql, args);
            inserted++;
        }
        return inserted;
    }

    private List<String> loadTableColumns(String table) {
        return jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns WHERE table_schema='public' AND table_name=? ORDER BY ordinal_position",
                String.class,
                table
        );
    }

    private Object normalizeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map || value instanceof List) {
            try {
                return objectMapper.writeValueAsString(value);
            } catch (Exception ex) {
                return value.toString();
            }
        }
        if (value instanceof LocalDate || value instanceof LocalDateTime) {
            return value.toString();
        }
        return value;
    }

    private String nextBackupNameBase(Path archivesPath) throws IOException {
        String date = DATE_FOLDER_FORMAT.format(LocalDate.now());
        int max = 0;
        try (var stream = Files.list(archivesPath)) {
            for (Path p : stream.toList()) {
                String name = p.getFileName().toString();
                Matcher matcher = NAME_PATTERN.matcher(name);
                if (!matcher.matches()) {
                    continue;
                }
                if (!date.equals(matcher.group(1))) {
                    continue;
                }
                int n = Integer.parseInt(matcher.group(2));
                if (n > max) {
                    max = n;
                }
            }
        }
        return "BackupGeneral" + date + "No" + (max + 1);
    }

    private Path findManifestPath(Path root) throws IOException {
        try (var stream = Files.walk(root, 3)) {
            return stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().equalsIgnoreCase("manifest.json"))
                    .sorted(Comparator.comparing(Path::toString))
                    .findFirst()
                    .orElse(null);
        }
    }

    private void unzipSecure(Path zipFile, Path targetDir) throws IOException {
        try (InputStream fis = Files.newInputStream(zipFile);
             BufferedInputStream bis = new BufferedInputStream(fis);
             ZipInputStream zis = new ZipInputStream(bis, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path out = targetDir.resolve(entry.getName()).normalize();
                if (!out.startsWith(targetDir)) {
                    throw new IOException("Ruta inválida dentro del ZIP: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    Files.copy(zis, out, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    private void writeZipEntry(ZipOutputStream zos, String path, byte[] payload) throws IOException {
        ZipEntry entry = new ZipEntry(path);
        zos.putNextEntry(entry);
        zos.write(payload);
        zos.closeEntry();
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format(Locale.ROOT, "%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "") + "\"";
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (Exception ex) {
            return null;
        }
    }

    private String sanitizeFolderName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "sin_nombre";
        }
        String cleaned = raw.trim().replaceAll("[\\\\/:*?\"<>|]", "_").replaceAll("\\s+", "_").replaceAll("_+", "_");
        cleaned = cleaned.replace("..", "_");
        if (cleaned.length() > 90) {
            cleaned = cleaned.substring(0, 90);
        }
        return cleaned.isBlank() ? "sin_nombre" : cleaned;
    }

    private void deleteRecursively(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    public record BackupExecutionResult(String archiveName, Path archivePath, String moduleSummaryJson) {
    }

    public record RestoreResult(String moduleResultsJson) {
    }

    private record ManifestEntry(String module, String table, String path, int rows, String sha256) {
    }
}
