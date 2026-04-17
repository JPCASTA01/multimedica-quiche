package com.medident.medident.services;

import com.medident.medident.model.ArchivoStorage;
import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.CirugiaDocumento;
import com.medident.medident.model.NotaOperatoriaCuenta;
import com.medident.medident.model.NotaOperatoriaCuentaDocumento;
import com.medident.medident.repositories.ArchivoStorageRepository;
import com.medident.medident.repositories.CirugiaDocumentoRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaDocumentoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ArchivoStorageService {

    private final SupabaseStorageService supabaseStorageService;
    private final ArchivoStorageRepository archivoStorageRepository;
    private final CirugiaDocumentoRepository cirugiaDocumentoRepository;
    private final NotaOperatoriaCuentaDocumentoRepository notaOperatoriaCuentaDocumentoRepository;

    @Value("${app.storage.cirugias:./storage/cirugias}")
    private String cirugiasStorageBase;

    public ArchivoStorageService(
            SupabaseStorageService supabaseStorageService,
            ArchivoStorageRepository archivoStorageRepository,
            CirugiaDocumentoRepository cirugiaDocumentoRepository,
            NotaOperatoriaCuentaDocumentoRepository notaOperatoriaCuentaDocumentoRepository
    ) {
        this.supabaseStorageService = supabaseStorageService;
        this.archivoStorageRepository = archivoStorageRepository;
        this.cirugiaDocumentoRepository = cirugiaDocumentoRepository;
        this.notaOperatoriaCuentaDocumentoRepository = notaOperatoriaCuentaDocumentoRepository;
    }

    public CirugiaDocumento guardarDocumentoCirugia(
            CalProcedimiento procedimiento,
            String tipo,
            MultipartFile file,
            String uploadedBy
    ) {
        if (procedimiento == null || procedimiento.getId() == null) {
            throw new IllegalArgumentException("Procedimiento invalido.");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar un archivo.");
        }

        String nombreOriginal = nombreOriginal(file);
        String folder = "procedimientos/" + procedimiento.getId();

        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadCirugia(file, folder);

        CirugiaDocumento doc = new CirugiaDocumento();
        doc.setProcedimiento(procedimiento);
        doc.setTipo(CirugiaDocumento.Tipo.from(tipo));
        doc.setNombreOriginal(nombreOriginal);
        doc.setStoredFilename(extraerNombreArchivo(upload.objectPath()));
        doc.setMimeType(upload.contentType());
        doc.setSizeBytes(upload.sizeBytes());
        doc.setUploadedAt(LocalDateTime.now());
        doc.setUploadedBy(uploadedBy);
        doc.setRutaRelativa(upload.objectPath());

        CirugiaDocumento savedDoc = cirugiaDocumentoRepository.save(doc);

        ArchivoStorage meta = new ArchivoStorage();
        meta.setBucket(upload.bucket());
        meta.setObjectPath(upload.objectPath());
        meta.setNombreOriginal(nombreOriginal);
        meta.setStoredFilename(savedDoc.getStoredFilename());
        meta.setMimeType(upload.contentType());
        meta.setSizeBytes(upload.sizeBytes());
        meta.setModulo(ArchivoStorage.Modulo.CIRUGIAS);
        meta.setEntidadTipo("CalProcedimiento");
        meta.setEntidadId(procedimiento.getId());
        meta.setEstado(ArchivoStorage.Estado.ACTIVO);
        meta.setUploadedAt(savedDoc.getUploadedAt());
        meta.setUploadedBy(uploadedBy);

        archivoStorageRepository.save(meta);

        return savedDoc;
    }

    public byte[] descargarDocumentoCirugia(CirugiaDocumento doc) throws IOException {
        if (doc == null) throw new IllegalArgumentException("Documento invalido.");
        return descargarPorRuta(doc.getRutaRelativa());
    }

    public void eliminarDocumentoCirugia(CirugiaDocumento doc, String deletedBy) throws IOException {
        if (doc == null) throw new IllegalArgumentException("Documento invalido.");
        eliminarPorRuta(doc.getRutaRelativa(), deletedBy);
    }

    public NotaOperatoriaCuentaDocumento guardarDocumentoNotaOperatoriaCuenta(
            NotaOperatoriaCuenta cuenta,
            String tipo,
            String seccion,
            String titulo,
            MultipartFile file,
            String uploadedBy
    ) {
        if (cuenta == null || cuenta.getId() == null) {
            throw new IllegalArgumentException("Cuenta de notas invalida.");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar un archivo.");
        }

        String nombreOriginal = nombreOriginal(file);
        String folder = "notas-cuenta/" + cuenta.getId();

        SupabaseStorageService.UploadResult upload = supabaseStorageService.uploadCirugia(file, folder);

        NotaOperatoriaCuentaDocumento doc = new NotaOperatoriaCuentaDocumento();
        doc.setCuenta(cuenta);
        doc.setTipo(NotaOperatoriaCuentaDocumento.Tipo.from(tipo));
        doc.setSeccion(NotaOperatoriaCuentaDocumento.Seccion.from(seccion));
        doc.setNombreOriginal(nombreOriginal);
        doc.setTitulo(safeTitle(titulo, nombreOriginal));
        doc.setStoredFilename(extraerNombreArchivo(upload.objectPath()));
        doc.setMimeType(upload.contentType());
        doc.setSizeBytes(upload.sizeBytes());
        doc.setUploadedAt(LocalDateTime.now());
        doc.setUploadedBy(uploadedBy);
        doc.setRutaRelativa(upload.objectPath());

        NotaOperatoriaCuentaDocumento savedDoc = notaOperatoriaCuentaDocumentoRepository.save(doc);

        ArchivoStorage meta = new ArchivoStorage();
        meta.setBucket(upload.bucket());
        meta.setObjectPath(upload.objectPath());
        meta.setNombreOriginal(nombreOriginal);
        meta.setStoredFilename(savedDoc.getStoredFilename());
        meta.setMimeType(upload.contentType());
        meta.setSizeBytes(upload.sizeBytes());
        meta.setModulo(ArchivoStorage.Modulo.CIRUGIAS);
        meta.setEntidadTipo("NotaOperatoriaCuenta");
        meta.setEntidadId(cuenta.getId());
        meta.setEstado(ArchivoStorage.Estado.ACTIVO);
        meta.setUploadedAt(savedDoc.getUploadedAt());
        meta.setUploadedBy(uploadedBy);
        archivoStorageRepository.save(meta);

        return savedDoc;
    }

    public byte[] descargarDocumentoNotaOperatoriaCuenta(NotaOperatoriaCuentaDocumento doc) throws IOException {
        if (doc == null) throw new IllegalArgumentException("Documento invalido.");
        return descargarPorRuta(doc.getRutaRelativa());
    }

    public void eliminarDocumentoNotaOperatoriaCuenta(NotaOperatoriaCuentaDocumento doc, String deletedBy) throws IOException {
        if (doc == null) throw new IllegalArgumentException("Documento invalido.");
        eliminarPorRuta(doc.getRutaRelativa(), deletedBy);
    }

    private byte[] descargarPorRuta(String rutaRelativa) throws IOException {
        validarRutaDocumento(rutaRelativa);

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(rutaRelativa);
        if (metaOpt.isPresent()) {
            return supabaseStorageService.download(
                    metaOpt.get().getBucket(),
                    metaOpt.get().getObjectPath()
            );
        }

        Path filePath = legacyPath(rutaRelativa);
        if (!Files.exists(filePath)) {
            throw new RuntimeException("Archivo no encontrado.");
        }

        return Files.readAllBytes(filePath);
    }

    private void eliminarPorRuta(String rutaRelativa, String deletedBy) throws IOException {
        validarRutaDocumento(rutaRelativa);

        Optional<ArchivoStorage> metaOpt = archivoStorageRepository.findByObjectPath(rutaRelativa);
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

        Path filePath = legacyPath(rutaRelativa);
        if (Files.exists(filePath)) {
            Files.delete(filePath);
        }
    }

    private void validarRutaDocumento(String rutaRelativa) {
        if (!StringUtils.hasText(rutaRelativa)) {
            throw new IllegalArgumentException("Ruta de documento invalida.");
        }
    }

    private String nombreOriginal(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (!StringUtils.hasText(name)) {
            return "documento";
        }
        return name.trim();
    }

    private String safeTitle(String title, String fallback) {
        if (StringUtils.hasText(title)) {
            return title.trim();
        }
        return fallback;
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

    private Path legacyPath(String rutaRelativa) {
        Path baseDir = Paths.get(cirugiasStorageBase).toAbsolutePath().normalize();
        return baseDir.resolve(rutaRelativa).normalize();
    }
}
