package com.medident.medident.services;

import com.medident.medident.model.ArchivoStorage;
import com.medident.medident.model.ImagenPaciente;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.TipoImagen;
import com.medident.medident.repositories.ArchivoStorageRepository;
import com.medident.medident.repositories.ImagenPacienteRepository;
import com.medident.medident.repositories.PacienteRepository;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class PacienteArchivoStorageService {

    private static final long MAX_FOTO_PERFIL_BYTES = 2L * 1024L * 1024L;
    private static final long MAX_ADJUNTO_BYTES = 10L * 1024L * 1024L;

    private static final Set<String> EXTENSIONES_FOTO_VALIDAS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> EXTENSIONES_ADJUNTOS_VALIDAS = Set.of(
            ".jpg", ".jpeg", ".png", ".webp", ".pdf"
    );

    private final SupabaseStorageService supabaseStorageService;
    private final ArchivoStorageRepository archivoStorageRepository;
    private final ImagenPacienteRepository imagenPacienteRepository;
    private final PacienteRepository pacienteRepository;

    public PacienteArchivoStorageService(
            SupabaseStorageService supabaseStorageService,
            ArchivoStorageRepository archivoStorageRepository,
            ImagenPacienteRepository imagenPacienteRepository,
            PacienteRepository pacienteRepository
    ) {
        this.supabaseStorageService = supabaseStorageService;
        this.archivoStorageRepository = archivoStorageRepository;
        this.imagenPacienteRepository = imagenPacienteRepository;
        this.pacienteRepository = pacienteRepository;
    }

    public ImagenPaciente guardarLaboratorio(
            Paciente paciente,
            String titulo,
            MultipartFile archivo,
            String uploadedBy
    ) {
        validarAdjuntoPaciente(archivo, "laboratorio");

        return guardarAdjuntoPaciente(
                paciente,
                titulo,
                archivo,
                uploadedBy,
                TipoImagen.LABORATORIO,
                "laboratorios"
        );
    }

    public ImagenPaciente guardarImagenVaria(
            Paciente paciente,
            String titulo,
            MultipartFile archivo,
            String uploadedBy
    ) {
        validarAdjuntoPaciente(archivo, "imagen o archivo");

        return guardarAdjuntoPaciente(
                paciente,
                titulo,
                archivo,
                uploadedBy,
                TipoImagen.VARIA,
                "varias"
        );
    }

    public Paciente guardarFotoPerfil(Paciente paciente, MultipartFile archivo, String uploadedBy) {
        if (paciente == null || paciente.getId() == null) {
            throw new IllegalArgumentException("Paciente inválido.");
        }
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar una imagen.");
        }

        validarFotoPerfil(archivo);

        String oldPath = paciente.getFotoPerfilPath();
        String folder = "pacientes/" + paciente.getId() + "/perfil";

        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadPaciente(archivo, folder);

        paciente.setFotoPerfilPath(upload.objectPath());
        paciente.setFotoPerfilNombreOriginal(nombreOriginal(archivo));
        paciente.setFotoPerfilActualizadaEn(LocalDateTime.now());
        Paciente savedPaciente = pacienteRepository.save(paciente);

        ArchivoStorage meta = new ArchivoStorage();
        meta.setBucket(upload.bucket());
        meta.setObjectPath(upload.objectPath());
        meta.setNombreOriginal(nombreOriginal(archivo));
        meta.setStoredFilename(extraerNombreArchivo(upload.objectPath()));
        meta.setMimeType(upload.contentType());
        meta.setSizeBytes(upload.sizeBytes());
        meta.setModulo(ArchivoStorage.Modulo.PACIENTES);
        meta.setEntidadTipo("PacienteFotoPerfil");
        meta.setEntidadId(savedPaciente.getId());
        meta.setEstado(ArchivoStorage.Estado.ACTIVO);
        meta.setUploadedAt(LocalDateTime.now());
        meta.setUploadedBy(uploadedBy);

        archivoStorageRepository.save(meta);

        if (StringUtils.hasText(oldPath) && !oldPath.equals(upload.objectPath())) {
            marcarArchivoComoEliminado(oldPath, uploadedBy, true);
        }

        return savedPaciente;
    }

    public void eliminarFotoPerfil(Paciente paciente, String deletedBy) {
        if (paciente == null || paciente.getId() == null) {
            throw new IllegalArgumentException("Paciente inválido.");
        }

        if (StringUtils.hasText(paciente.getFotoPerfilPath())) {
            marcarArchivoComoEliminado(paciente.getFotoPerfilPath(), deletedBy, true);
        }

        paciente.setFotoPerfilPath(null);
        paciente.setFotoPerfilNombreOriginal(null);
        paciente.setFotoPerfilActualizadaEn(null);
        pacienteRepository.save(paciente);
    }

    public byte[] descargarFotoPerfil(Paciente paciente) throws IOException {
        validarFotoPerfilPaciente(paciente);
        return supabaseStorageService.download(supabaseStorageService.bucketPacientes(), paciente.getFotoPerfilPath());
    }

    public String detectarContentTypeFotoPerfil(Paciente paciente) {
        if (paciente == null || !StringUtils.hasText(paciente.getFotoPerfilPath())) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(paciente.getFotoPerfilPath());
        if (metaOpt.isPresent() && StringUtils.hasText(metaOpt.get().getMimeType())) {
            return metaOpt.get().getMimeType().trim();
        }

        return guessContentTypeByName(paciente.getFotoPerfilPath());
    }

    public byte[] descargarAdjunto(ImagenPaciente imagen, Path uploadRoot) throws IOException {
        validarImagen(imagen);

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(imagen.getNombreArchivo());
        if (metaOpt.isPresent()) {
            ArchivoStorage meta = metaOpt.get();
            return supabaseStorageService.download(meta.getBucket(), meta.getObjectPath());
        }

        Path archivo = uploadRoot.resolve(imagen.getNombreArchivo()).normalize();
        if (!Files.exists(archivo)) {
            throw new RuntimeException("Archivo no encontrado.");
        }

        return Files.readAllBytes(archivo);
    }

    public String detectarContentType(ImagenPaciente imagen, Path uploadRoot) throws IOException {
        if (imagen == null || !StringUtils.hasText(imagen.getNombreArchivo())) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(imagen.getNombreArchivo());
        if (metaOpt.isPresent() && StringUtils.hasText(metaOpt.get().getMimeType())) {
            return metaOpt.get().getMimeType().trim();
        }

        Path archivo = uploadRoot.resolve(imagen.getNombreArchivo()).normalize();
        if (Files.exists(archivo)) {
            String probed = Files.probeContentType(archivo);
            if (StringUtils.hasText(probed)) {
                return probed.trim();
            }
        }

        return guessContentTypeByName(imagen.getNombreArchivo());
    }

    public void eliminarAdjunto(ImagenPaciente imagen, String deletedBy, Path uploadRoot) throws IOException {
        validarImagen(imagen);

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(imagen.getNombreArchivo());
        if (metaOpt.isPresent()) {
            ArchivoStorage meta = metaOpt.get();

            if (meta.getEstado() == ArchivoStorage.Estado.ACTIVO) {
                supabaseStorageService.delete(meta.getBucket(), meta.getObjectPath());
                meta.setEstado(ArchivoStorage.Estado.ELIMINADO);
                meta.setDeletedAt(LocalDateTime.now());
                meta.setDeletedBy(deletedBy);
                archivoStorageRepository.save(meta);
            }
            return;
        }

        Path archivo = uploadRoot.resolve(imagen.getNombreArchivo()).normalize();
        Files.deleteIfExists(archivo);
    }

    private ImagenPaciente guardarAdjuntoPaciente(
            Paciente paciente,
            String titulo,
            MultipartFile archivo,
            String uploadedBy,
            TipoImagen tipoImagen,
            String carpeta
    ) {
        if (paciente == null || paciente.getId() == null) {
            throw new IllegalArgumentException("Paciente inválido.");
        }
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar un archivo.");
        }

        String tituloLimpio = StringUtils.hasText(titulo) ? titulo.trim() : nombreOriginal(archivo);

        String folder = "pacientes/" + paciente.getId() + "/" + carpeta;
        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadPaciente(archivo, folder);

        ImagenPaciente imagen = new ImagenPaciente();
        imagen.setTitulo(tituloLimpio);
        imagen.setNombreArchivo(upload.objectPath());
        imagen.setTipo(tipoImagen);
        imagen.setPaciente(paciente);
        imagen.setFechaSubida(LocalDateTime.now());

        ImagenPaciente saved = imagenPacienteRepository.save(imagen);

        ArchivoStorage meta = new ArchivoStorage();
        meta.setBucket(upload.bucket());
        meta.setObjectPath(upload.objectPath());
        meta.setNombreOriginal(nombreOriginal(archivo));
        meta.setStoredFilename(extraerNombreArchivo(upload.objectPath()));
        meta.setMimeType(upload.contentType());
        meta.setSizeBytes(upload.sizeBytes());
        meta.setModulo(ArchivoStorage.Modulo.PACIENTES);
        meta.setEntidadTipo("Paciente");
        meta.setEntidadId(paciente.getId());
        meta.setEstado(ArchivoStorage.Estado.ACTIVO);
        meta.setUploadedAt(saved.getFechaSubida());
        meta.setUploadedBy(uploadedBy);

        archivoStorageRepository.save(meta);

        return saved;
    }

    private void validarFotoPerfil(MultipartFile archivo) {
        String original = nombreOriginal(archivo).toLowerCase(Locale.ROOT);
        String extension = extraerExtension(original);
        String contentType = archivo.getContentType() == null ? "" : archivo.getContentType().trim().toLowerCase(Locale.ROOT);

        if (!EXTENSIONES_FOTO_VALIDAS.contains(extension)) {
            throw new IllegalArgumentException("La foto debe ser JPG, JPEG, PNG o WEBP.");
        }

        if (!contentType.startsWith("image/")) {
            throw new IllegalArgumentException("El archivo seleccionado no es una imagen válida.");
        }

        if (archivo.getSize() > MAX_FOTO_PERFIL_BYTES) {
            throw new IllegalArgumentException("La foto de perfil no puede superar 2 MB.");
        }
    }

    private void validarAdjuntoPaciente(MultipartFile archivo, String tipoVisible) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar un archivo.");
        }

        String original = nombreOriginal(archivo).toLowerCase(Locale.ROOT);
        String extension = extraerExtension(original);
        String contentType = archivo.getContentType() == null ? "" : archivo.getContentType().trim().toLowerCase(Locale.ROOT);

        if (!EXTENSIONES_ADJUNTOS_VALIDAS.contains(extension)) {
            throw new IllegalArgumentException("El " + tipoVisible + " debe ser JPG, JPEG, PNG, WEBP o PDF.");
        }

        boolean mimeValido = contentType.startsWith("image/") || "application/pdf".equals(contentType);
        if (!mimeValido) {
            throw new IllegalArgumentException("El archivo seleccionado no tiene un formato permitido.");
        }

        if (archivo.getSize() > MAX_ADJUNTO_BYTES) {
            throw new IllegalArgumentException("El archivo no puede superar 10 MB.");
        }
    }

    private void validarFotoPerfilPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new IllegalArgumentException("Paciente inválido.");
        }
        if (!StringUtils.hasText(paciente.getFotoPerfilPath())) {
            throw new IllegalArgumentException("El paciente no tiene foto de perfil.");
        }
    }

    private void marcarArchivoComoEliminado(String objectPath, String deletedBy, boolean borrarRemoto) {
        if (!StringUtils.hasText(objectPath)) return;

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(objectPath);
        if (metaOpt.isPresent()) {
            ArchivoStorage meta = metaOpt.get();
            if (meta.getEstado() == ArchivoStorage.Estado.ACTIVO) {
                if (borrarRemoto) {
                    supabaseStorageService.delete(meta.getBucket(), meta.getObjectPath());
                }
                meta.setEstado(ArchivoStorage.Estado.ELIMINADO);
                meta.setDeletedAt(LocalDateTime.now());
                meta.setDeletedBy(deletedBy);
                archivoStorageRepository.save(meta);
            }
            return;
        }

        if (borrarRemoto) {
            supabaseStorageService.delete(supabaseStorageService.bucketPacientes(), objectPath);
        }
    }

    private void validarImagen(ImagenPaciente imagen) {
        if (imagen == null) {
            throw new IllegalArgumentException("Imagen inválida.");
        }
        if (!StringUtils.hasText(imagen.getNombreArchivo())) {
            throw new IllegalArgumentException("Ruta de archivo inválida.");
        }
    }

    private String nombreOriginal(MultipartFile archivo) {
        String name = archivo.getOriginalFilename();
        if (!StringUtils.hasText(name)) {
            return "archivo";
        }
        return name.trim();
    }

    private String extraerNombreArchivo(String objectPath) {
        if (!StringUtils.hasText(objectPath)) {
            return "archivo";
        }
        int idx = objectPath.lastIndexOf('/');
        return (idx >= 0 && idx < objectPath.length() - 1)
                ? objectPath.substring(idx + 1)
                : objectPath;
    }

    private String extraerExtension(String nombre) {
        if (!StringUtils.hasText(nombre)) return "";
        int idx = nombre.lastIndexOf('.');
        if (idx < 0 || idx >= nombre.length() - 1) return "";
        return nombre.substring(idx).toLowerCase(Locale.ROOT);
    }

    private String guessContentTypeByName(String name) {
        String value = (name == null ? "" : name.trim().toLowerCase(Locale.ROOT));

        if (value.endsWith(".png")) return "image/png";
        if (value.endsWith(".jpg") || value.endsWith(".jpeg")) return "image/jpeg";
        if (value.endsWith(".gif")) return "image/gif";
        if (value.endsWith(".webp")) return "image/webp";
        if (value.endsWith(".bmp")) return "image/bmp";
        if (value.endsWith(".pdf")) return "application/pdf";

        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
}