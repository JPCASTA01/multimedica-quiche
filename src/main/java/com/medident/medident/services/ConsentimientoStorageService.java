package com.medident.medident.services;

import com.medident.medident.model.ArchivoStorage;
import com.medident.medident.model.ConsentimientoInformado;
import com.medident.medident.repositories.ArchivoStorageRepository;
import com.medident.medident.repositories.ConsentimientoInformadoRepository;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ConsentimientoStorageService {

    private final SupabaseStorageService supabaseStorageService;
    private final ArchivoStorageRepository archivoStorageRepository;
    private final ConsentimientoInformadoRepository consentimientoInformadoRepository;

    public ConsentimientoStorageService(
            SupabaseStorageService supabaseStorageService,
            ArchivoStorageRepository archivoStorageRepository,
            ConsentimientoInformadoRepository consentimientoInformadoRepository
    ) {
        this.supabaseStorageService = supabaseStorageService;
        this.archivoStorageRepository = archivoStorageRepository;
        this.consentimientoInformadoRepository = consentimientoInformadoRepository;
    }

    public ConsentimientoInformado crear(String nombre, MultipartFile archivo) {
        if (!StringUtils.hasText(nombre)) {
            throw new IllegalArgumentException("Nombre requerido.");
        }
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Archivo requerido.");
        }

        byte[] bytesArchivo = leerBytes(archivo);
        String safeNombre = nombre.trim();
        String folder = "consentimientos";
        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadSistema(archivo, folder);

        ConsentimientoInformado doc = new ConsentimientoInformado();
        doc.setNombre(safeNombre);
        doc.setOriginalFilename(nombreOriginal(archivo));
        doc.setContentType(contentType(archivo));
        doc.setData(bytesArchivo);
        doc.setStorageBucket(upload.bucket());
        doc.setStorageObjectPath(upload.objectPath());
        doc.setStorageMigrado(true);

        ConsentimientoInformado saved = consentimientoInformadoRepository.save(doc);

        ArchivoStorage meta = new ArchivoStorage();
        meta.setBucket(upload.bucket());
        meta.setObjectPath(upload.objectPath());
        meta.setNombreOriginal(saved.getOriginalFilename());
        meta.setStoredFilename(extraerNombreArchivo(upload.objectPath()));
        meta.setMimeType(saved.getContentType());
        meta.setSizeBytes(upload.sizeBytes());
        meta.setModulo(ArchivoStorage.Modulo.SISTEMA);
        meta.setEntidadTipo("ConsentimientoInformado");
        meta.setEntidadId(saved.getId());
        meta.setEstado(ArchivoStorage.Estado.ACTIVO);
        meta.setUploadedAt(LocalDateTime.now());
        meta.setUploadedBy("sistema");

        archivoStorageRepository.save(meta);

        return saved;
    }

    public ConsentimientoInformado editar(Long id, String nombre, MultipartFile archivo) {
        ConsentimientoInformado doc = consentimientoInformadoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado"));

        if (!StringUtils.hasText(nombre)) {
            throw new IllegalArgumentException("Nombre requerido.");
        }

        doc.setNombre(nombre.trim());

        if (archivo != null && !archivo.isEmpty()) {
            reemplazarArchivo(doc, archivo);
        }

        return consentimientoInformadoRepository.save(doc);
    }

    public byte[] descargar(ConsentimientoInformado doc) throws IOException {
        if (doc == null) {
            throw new IllegalArgumentException("Documento inválido.");
        }

        if (StringUtils.hasText(doc.getStorageBucket()) && StringUtils.hasText(doc.getStorageObjectPath())) {
            return supabaseStorageService.download(doc.getStorageBucket(), doc.getStorageObjectPath());
        }

        byte[] data = doc.getData();
        if (data == null || data.length == 0) {
            throw new RuntimeException("El documento no tiene contenido.");
        }

        return data;
    }

    public void eliminar(Long id) throws IOException {
        ConsentimientoInformado doc = consentimientoInformadoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado"));

        if (StringUtils.hasText(doc.getStorageBucket()) && StringUtils.hasText(doc.getStorageObjectPath())) {
            supabaseStorageService.delete(doc.getStorageBucket(), doc.getStorageObjectPath());

            archivoStorageRepository.findByObjectPath(doc.getStorageObjectPath()).ifPresent(meta -> {
                meta.setEstado(ArchivoStorage.Estado.ELIMINADO);
                meta.setDeletedAt(LocalDateTime.now());
                meta.setDeletedBy("sistema");
                archivoStorageRepository.save(meta);
            });
        }

        consentimientoInformadoRepository.delete(doc);
    }

    private void reemplazarArchivo(ConsentimientoInformado doc, MultipartFile archivo) {
        byte[] bytesArchivo = leerBytes(archivo);

        String oldBucket = doc.getStorageBucket();
        String oldObjectPath = doc.getStorageObjectPath();

        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadSistema(archivo, "consentimientos");

        doc.setOriginalFilename(nombreOriginal(archivo));
        doc.setContentType(contentType(archivo));
        doc.setData(bytesArchivo);
        doc.setStorageBucket(upload.bucket());
        doc.setStorageObjectPath(upload.objectPath());
        doc.setStorageMigrado(true);

        if (StringUtils.hasText(oldBucket) && StringUtils.hasText(oldObjectPath)) {
            try {
                supabaseStorageService.delete(oldBucket, oldObjectPath);
            } catch (Exception ignored) {
            }

            archivoStorageRepository.findByObjectPath(oldObjectPath).ifPresent(meta -> {
                meta.setEstado(ArchivoStorage.Estado.ELIMINADO);
                meta.setDeletedAt(LocalDateTime.now());
                meta.setDeletedBy("sistema");
                archivoStorageRepository.save(meta);
            });
        }

        Optional<ArchivoStorage> metaExistente = archivoStorageRepository.findByObjectPath(upload.objectPath());
        if (metaExistente.isEmpty()) {
            ArchivoStorage meta = new ArchivoStorage();
            meta.setBucket(upload.bucket());
            meta.setObjectPath(upload.objectPath());
            meta.setNombreOriginal(doc.getOriginalFilename());
            meta.setStoredFilename(extraerNombreArchivo(upload.objectPath()));
            meta.setMimeType(doc.getContentType());
            meta.setSizeBytes(upload.sizeBytes());
            meta.setModulo(ArchivoStorage.Modulo.SISTEMA);
            meta.setEntidadTipo("ConsentimientoInformado");
            meta.setEntidadId(doc.getId());
            meta.setEstado(ArchivoStorage.Estado.ACTIVO);
            meta.setUploadedAt(LocalDateTime.now());
            meta.setUploadedBy("sistema");
            archivoStorageRepository.save(meta);
        }
    }

    private byte[] leerBytes(MultipartFile archivo) {
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo.", e);
        }
    }

    private String nombreOriginal(MultipartFile archivo) {
        String name = archivo.getOriginalFilename();
        if (!StringUtils.hasText(name)) {
            return "documento";
        }
        return name.trim();
    }

    private String contentType(MultipartFile archivo) {
        String ct = archivo.getContentType();
        if (!StringUtils.hasText(ct)) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        return ct.trim();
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
}