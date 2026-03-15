package com.medident.medident.services;

import com.medident.medident.model.ArchivoStorage;
import com.medident.medident.model.ImagenPaciente;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.TipoImagen;
import com.medident.medident.repositories.ArchivoStorageRepository;
import com.medident.medident.repositories.ImagenPacienteRepository;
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

@Service
public class PacienteArchivoStorageService {

    private final SupabaseStorageService supabaseStorageService;
    private final ArchivoStorageRepository archivoStorageRepository;
    private final ImagenPacienteRepository imagenPacienteRepository;

    public PacienteArchivoStorageService(
            SupabaseStorageService supabaseStorageService,
            ArchivoStorageRepository archivoStorageRepository,
            ImagenPacienteRepository imagenPacienteRepository
    ) {
        this.supabaseStorageService = supabaseStorageService;
        this.archivoStorageRepository = archivoStorageRepository;
        this.imagenPacienteRepository = imagenPacienteRepository;
    }

    public ImagenPaciente guardarLaboratorio(
            Paciente paciente,
            String titulo,
            MultipartFile archivo,
            String uploadedBy
    ) {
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
        return guardarAdjuntoPaciente(
                paciente,
                titulo,
                archivo,
                uploadedBy,
                TipoImagen.VARIA,
                "varias"
        );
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

        String folder = "pacientes/" + paciente.getId() + "/" + carpeta;
        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadPaciente(archivo, folder);

        ImagenPaciente imagen = new ImagenPaciente();
        imagen.setTitulo(titulo);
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