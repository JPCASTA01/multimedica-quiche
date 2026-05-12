package com.medident.medident.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/general")
public class GeneralController {
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String REQUIRED_CONFIRMATION = "RESTAURAR";
    private static final List<String> ALLOWED_DAYS = List.of("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday");
    private final ObjectMapper objectMapper;

    public GeneralController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public String index() {
        return "general/index";
    }

    @GetMapping("/backup")
    public String backupGeneral(Model model) {
        BackupPaths backupPaths = resolveBackupPaths();
        BackupScheduleView schedule = resolveBackupSchedule();
        model.addAttribute("backupPoints", listBackupPoints(backupPaths.localArchivesPath()));
        model.addAttribute("scheduleDayOfWeek", schedule.dayOfWeek());
        model.addAttribute("scheduleTime", schedule.time());
        model.addAttribute("dayOptions", ALLOWED_DAYS);
        return "general/backup-general";
    }

    @PostMapping("/backup/run")
    public String runBackup(RedirectAttributes ra) {
        try {
            Path scriptPath = Paths.get("ops", "backup", "backup.ps1").toAbsolutePath();
            ProcessResult result = runPowerShellScript(scriptPath, List.of("-ForceFullBackup"));
            if (result.exitCode() == 0) {
                ra.addFlashAttribute("backupOk", "Backup general ejecutado correctamente.");
            } else {
                ra.addFlashAttribute("backupError", "El backup falló. Revisa logs: " + compact(result.stderr()));
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("backupError", "No se pudo ejecutar backup: " + ex.getMessage());
        }
        return "redirect:/general/backup";
    }

    @PostMapping("/backup/schedule")
    public String updateBackupSchedule(@RequestParam("dayOfWeek") String dayOfWeek,
                                       @RequestParam("time") String time,
                                       @RequestParam(value = "applyNow", defaultValue = "false") boolean applyNow,
                                       RedirectAttributes ra) {
        String normalizedDay = normalizeDay(dayOfWeek);
        if (normalizedDay == null) {
            ra.addFlashAttribute("backupError", "Día inválido para programación.");
            return "redirect:/general/backup";
        }
        if (!isValidTime(time)) {
            ra.addFlashAttribute("backupError", "Hora inválida. Usa formato HH:mm.");
            return "redirect:/general/backup";
        }

        try {
            saveBackupSchedule(normalizedDay, time);
            if (applyNow) {
                Path installScript = Paths.get("ops", "backup", "install-scheduled-task.ps1").toAbsolutePath();
                ProcessResult result = runPowerShellScript(installScript, List.of());
                if (result.exitCode() == 0) {
                    ra.addFlashAttribute("backupOk", "Programación guardada y tarea semanal aplicada correctamente.");
                } else {
                    ra.addFlashAttribute("backupError", "Programación guardada, pero no se pudo aplicar la tarea en Windows: " + compact(result.stderr()));
                }
            } else {
                ra.addFlashAttribute("backupOk", "Programación guardada en el sistema.");
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("backupError", "No se pudo actualizar programación: " + ex.getMessage());
        }
        return "redirect:/general/backup";
    }

    @PostMapping("/backup/restore")
    public String restoreBackup(@RequestParam("archiveName") String archiveName,
                                @RequestParam("restoreMode") String restoreMode,
                                @RequestParam("confirmText") String confirmText,
                                RedirectAttributes ra) {
        if (!REQUIRED_CONFIRMATION.equalsIgnoreCase(confirmText == null ? "" : confirmText.trim())) {
            ra.addFlashAttribute("backupError", "Confirmación inválida. Escribe RESTAURAR para continuar.");
            return "redirect:/general/backup";
        }

        try {
            BackupPaths backupPaths = resolveBackupPaths();
            Path archivePath = backupPaths.localArchivesPath().resolve(archiveName);
            if (!Files.exists(archivePath)) {
                ra.addFlashAttribute("backupError", "No se encontró el punto de restauración seleccionado.");
                return "redirect:/general/backup";
            }

            List<String> args = new ArrayList<>();
            args.add("-BackupArchivePath");
            args.add(archivePath.toString());
            if ("DOCUMENTOS".equalsIgnoreCase(restoreMode)) {
                args.add("-SkipDatabaseRestore");
            }

            Path scriptPath = Paths.get("ops", "backup", "restore.ps1").toAbsolutePath();
            ProcessResult result = runPowerShellScript(scriptPath, args);
            if (result.exitCode() == 0) {
                ra.addFlashAttribute("backupOk", "Restauración ejecutada correctamente.");
            } else {
                ra.addFlashAttribute("backupError", "La restauración falló. Revisa logs: " + compact(result.stderr()));
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("backupError", "No se pudo ejecutar restauración: " + ex.getMessage());
        }
        return "redirect:/general/backup";
    }

    @PostMapping("/backup/restore-local")
    public String restoreBackupLocal(
            @RequestPart(value = "archiveFile", required = false) MultipartFile archiveFile,
            @RequestPart(value = "restoreFiles", required = false) MultipartFile[] restoreFiles,
            @RequestParam("restoreMode") String restoreMode,
            @RequestParam("confirmText") String confirmText,
            @RequestParam("confirmText2") String confirmText2,
            RedirectAttributes ra) {
        if (!REQUIRED_CONFIRMATION.equalsIgnoreCase(confirmText == null ? "" : confirmText.trim())
                || !"SI RESTAURAR".equalsIgnoreCase(confirmText2 == null ? "" : confirmText2.trim())) {
            ra.addFlashAttribute("backupError", "Confirmación inválida. Debes escribir RESTAURAR y SI RESTAURAR.");
            return "redirect:/general/backup";
        }

        Path tempArchive = null;
        try {
            MultipartFile selected = pickArchiveFile(archiveFile, restoreFiles);
            if (selected == null || selected.isEmpty()) {
                ra.addFlashAttribute("backupError", "Debes seleccionar una carpeta/archivo local que contenga el backup (.7z).");
                return "redirect:/general/backup";
            }

            String originalName = selected.getOriginalFilename() == null ? "backup.7z" : selected.getOriginalFilename();
            tempArchive = Files.createTempFile("backup-restore-", "-" + sanitizeFilename(originalName));
            Files.copy(selected.getInputStream(), tempArchive, StandardCopyOption.REPLACE_EXISTING);

            List<String> args = new ArrayList<>();
            args.add("-BackupArchivePath");
            args.add(tempArchive.toString());
            if ("DOCUMENTOS".equalsIgnoreCase(restoreMode)) {
                args.add("-SkipDatabaseRestore");
            }

            Path scriptPath = Paths.get("ops", "backup", "restore.ps1").toAbsolutePath();
            ProcessResult result = runPowerShellScript(scriptPath, args);
            if (result.exitCode() == 0) {
                ra.addFlashAttribute("backupOk", "Restauración local ejecutada correctamente.");
            } else {
                ra.addFlashAttribute("backupError", "La restauración falló. Revisa logs: " + compact(result.stderr()));
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("backupError", "No se pudo ejecutar restauración local: " + ex.getMessage());
        } finally {
            if (tempArchive != null) {
                try {
                    Files.deleteIfExists(tempArchive);
                } catch (IOException ignored) {
                }
            }
        }

        return "redirect:/general/backup";
    }

    @GetMapping("/backup/download")
    public ResponseEntity<ByteArrayResource> downloadBackup(@RequestParam("archiveName") String archiveName) throws IOException {
        BackupPaths backupPaths = resolveBackupPaths();
        Path archivePath = backupPaths.localArchivesPath().resolve(archiveName).normalize();
        if (!archivePath.startsWith(backupPaths.localArchivesPath()) || !Files.exists(archivePath) || !Files.isRegularFile(archivePath)) {
            return ResponseEntity.notFound().build();
        }

        byte[] bytes = Files.readAllBytes(archivePath);
        ByteArrayResource resource = new ByteArrayResource(bytes);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(bytes.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + archivePath.getFileName() + "\"")
                .body(resource);
    }

    private BackupPaths resolveBackupPaths() {
        Path configPath = Paths.get("ops", "backup", "backup.config.json").toAbsolutePath();
        Path defaultLocalRoot = Paths.get("C:\\Users\\JoseC\\AppData\\Local\\MultimedicaQuiche\\backups");
        if (!Files.exists(configPath)) {
            return new BackupPaths(defaultLocalRoot, defaultLocalRoot.resolve("archives"));
        }

        try {
            JsonNode root = objectMapper.readTree(Files.readString(configPath, StandardCharsets.UTF_8));
            String localRootText = root.path("backupRootLocal").asText(defaultLocalRoot.toString());
            Path localRoot = Paths.get(localRootText);
            return new BackupPaths(localRoot, localRoot.resolve("archives"));
        } catch (IOException ex) {
            return new BackupPaths(defaultLocalRoot, defaultLocalRoot.resolve("archives"));
        }
    }

    private BackupScheduleView resolveBackupSchedule() {
        Path configPath = Paths.get("ops", "backup", "backup.config.json").toAbsolutePath();
        if (!Files.exists(configPath)) {
            return new BackupScheduleView("Saturday", "01:00");
        }
        try {
            JsonNode root = objectMapper.readTree(Files.readString(configPath, StandardCharsets.UTF_8));
            String day = root.path("scheduleDayOfWeek").asText("Saturday");
            String time = root.path("scheduleTime").asText("01:00");
            if (!ALLOWED_DAYS.contains(day)) {
                day = "Saturday";
            }
            if (!isValidTime(time)) {
                time = "01:00";
            }
            return new BackupScheduleView(day, time);
        } catch (IOException ex) {
            return new BackupScheduleView("Saturday", "01:00");
        }
    }

    private void saveBackupSchedule(String dayOfWeek, String time) throws IOException {
        Path configPath = Paths.get("ops", "backup", "backup.config.json").toAbsolutePath();
        ObjectNode root;
        if (Files.exists(configPath)) {
            JsonNode parsed = objectMapper.readTree(Files.readString(configPath, StandardCharsets.UTF_8));
            if (parsed instanceof ObjectNode objectNode) {
                root = objectNode;
            } else {
                root = objectMapper.createObjectNode();
            }
        } else {
            root = objectMapper.createObjectNode();
        }

        root.put("scheduleDayOfWeek", dayOfWeek);
        root.put("scheduleTime", time);

        String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root) + System.lineSeparator();
        Files.writeString(configPath, json, StandardCharsets.UTF_8);
    }

    private String normalizeDay(String dayOfWeek) {
        if (dayOfWeek == null) return null;
        for (String day : ALLOWED_DAYS) {
            if (day.equalsIgnoreCase(dayOfWeek.trim())) {
                return day;
            }
        }
        return null;
    }

    private boolean isValidTime(String time) {
        if (time == null || !time.matches("^\\d{2}:\\d{2}$")) return false;
        String[] parts = time.split(":");
        int hh = Integer.parseInt(parts[0]);
        int mm = Integer.parseInt(parts[1]);
        return hh >= 0 && hh <= 23 && mm >= 0 && mm <= 59;
    }

    private List<BackupPointView> listBackupPoints(Path archivesPath) {
        List<BackupPointView> points = new ArrayList<>();
        if (!Files.exists(archivesPath)) {
            return points;
        }

        Path manifestsDir = archivesPath.getParent() == null ? null : archivesPath.getParent().resolve("manifests");

        try (var stream = Files.list(archivesPath)) {
            stream.filter(path -> path.getFileName().toString().startsWith("medident-backup-") && path.getFileName().toString().endsWith(".7z"))
                .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                .limit(100)
                .forEach(path -> {
                    try {
                        String fileName = path.getFileName().toString();
                        long bytes = Files.size(path);
                        Instant updated = Files.getLastModifiedTime(path).toInstant();
                        String updatedText = TS_FORMAT.format(updated.atZone(ZoneId.systemDefault()));
                        String baseName = fileName.substring(0, fileName.length() - 3);
                        boolean checksumFound = Files.exists(path.getParent().resolve(baseName + "sha256"));
                        boolean manifestFound = manifestsDir != null && Files.exists(manifestsDir.resolve(baseName + "manifest.json"));
                        points.add(new BackupPointView(fileName, readableSize(bytes), updatedText, checksumFound, manifestFound));
                    } catch (IOException ignored) {
                        // Saltar archivos con metadata no legible sin romper listado.
                    }
                });
        } catch (IOException ignored) {
            // Si no se puede listar, la UI ya mostrara estado de disponibilidad.
        }
        return points;
    }

    private ProcessResult runPowerShellScript(Path scriptPath, List<String> extraArgs) throws IOException, InterruptedException {
        List<String> candidates = powerShellCandidates();
        IOException lastStartError = null;

        for (String shell : candidates) {
            List<String> command = new ArrayList<>();
            command.add(shell);
            command.add("-NoProfile");
            command.add("-ExecutionPolicy");
            command.add("Bypass");
            command.add("-File");
            command.add(scriptPath.toString());
            command.add("-ConfigPath");
            command.add(Paths.get("ops", "backup", "backup.config.json").toAbsolutePath().toString());
            command.addAll(extraArgs);

            try {
                ProcessBuilder pb = new ProcessBuilder(command);
                pb.redirectErrorStream(false);
                Process process = pb.start();
                int exitCode = process.waitFor();
                String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
                return new ProcessResult(exitCode, stdout, stderr);
            } catch (IOException ex) {
                lastStartError = ex;
            }
        }

        String shellList = String.join(", ", candidates);
        String detail = (lastStartError == null) ? "No se pudo iniciar el proceso." : lastStartError.getMessage();
        throw new IOException("No se encontró un ejecutable de PowerShell compatible (" + shellList + "). " + detail, lastStartError);
    }

    private List<String> powerShellCandidates() {
        String osName = System.getProperty("os.name", "").toLowerCase();
        if (osName.contains("win")) {
            return List.of("powershell", "pwsh");
        }
        return List.of("pwsh", "powershell");
    }

    private String readableSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        if (size < 1024L * 1024L * 1024L) return String.format("%.1f MB", size / (1024.0 * 1024.0));
        return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0));
    }

    private MultipartFile pickArchiveFile(MultipartFile archiveFile, MultipartFile[] restoreFiles) {
        if (archiveFile != null && !archiveFile.isEmpty() && is7zFile(archiveFile.getOriginalFilename())) {
            return archiveFile;
        }

        if (restoreFiles != null) {
            for (MultipartFile file : restoreFiles) {
                if (file != null && !file.isEmpty() && is7zFile(file.getOriginalFilename())) {
                    return file;
                }
            }
        }
        return null;
    }

    private boolean is7zFile(String name) {
        if (name == null) {
            return false;
        }
        return name.toLowerCase().endsWith(".7z");
    }

    private String sanitizeFilename(String name) {
        String cleaned = name.replace("\\", "_").replace("/", "_").replace("..", "_");
        if (cleaned.isBlank()) {
            return "backup.7z";
        }
        return cleaned;
    }

    private String compact(String text) {
        if (text == null) return "";
        String normalized = text.replace("\r", " ").replace("\n", " ").trim();
        if (normalized.length() <= 240) return normalized;
        return normalized.substring(0, 240) + "...";
    }

    private record BackupPaths(Path localRoot, Path localArchivesPath) {
    }

    private record BackupScheduleView(String dayOfWeek, String time) {
    }

    private record BackupPointView(String archiveName, String sizeText, String updatedAt, boolean checksumFound, boolean manifestFound) {
    }

    private record ProcessResult(int exitCode, String stdout, String stderr) {
    }
}
