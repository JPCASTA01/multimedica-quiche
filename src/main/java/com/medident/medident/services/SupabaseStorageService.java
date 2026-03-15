package com.medident.medident.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.config.SupabaseProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpMethod;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

@Service
public class SupabaseStorageService {

    private final RestClient supabaseRestClient;
    private final SupabaseProperties properties;
    private final ObjectMapper objectMapper;

    public SupabaseStorageService(
            RestClient supabaseRestClient,
            SupabaseProperties properties,
            ObjectMapper objectMapper
    ) {
        this.supabaseRestClient = supabaseRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public UploadResult uploadPaciente(MultipartFile file, String folder) {
        return upload(properties.getStorage().getBucket().getPacientes(), folder, file);
    }

    public UploadResult uploadCirugia(MultipartFile file, String folder) {
        return upload(properties.getStorage().getBucket().getCirugias(), folder, file);
    }

    public UploadResult uploadFarmacia(MultipartFile file, String folder) {
        return upload(properties.getStorage().getBucket().getFarmacia(), folder, file);
    }

    public UploadResult uploadSistema(MultipartFile file, String folder) {
        return upload(properties.getStorage().getBucket().getSistema(), folder, file);
    }

    public UploadResult upload(String bucket, String folder, MultipartFile file) {
        validarStorageActivo();
        validarArchivo(file);
        validarBucket(bucket);

        String objectPath = buildObjectPath(folder, file.getOriginalFilename());
        byte[] bytes = readBytes(file);
        String contentType = detectContentType(file);

        supabaseRestClient.post()
                .uri("/storage/v1/object/" + encodePath(bucket) + "/" + encodePath(objectPath))
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .header("x-upsert", "false")
                .body(bytes)
                .retrieve()
                .toBodilessEntity();

        return new UploadResult(
                bucket,
                objectPath,
                safeFileName(file.getOriginalFilename()),
                contentType,
                file.getSize()
        );
    }

    public UploadResult upload(String bucket, String folder, byte[] bytes, String originalFilename, String contentType) {
        validarStorageActivo();
        validarBucket(bucket);

        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Archivo vacío.");
        }

        if (bytes.length > properties.getStorage().getMaxFileSizeBytes()) {
            throw new IllegalArgumentException("El archivo excede el tamaño máximo permitido.");
        }

        String safeName = safeFileName(originalFilename);
        String path = buildObjectPath(folder, safeName);
        String type = StringUtils.hasText(contentType) ? contentType.trim() : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        supabaseRestClient.post()
                .uri("/storage/v1/object/" + encodePath(bucket) + "/" + encodePath(path))
                .header(HttpHeaders.CONTENT_TYPE, type)
                .header("x-upsert", "false")
                .body(bytes)
                .retrieve()
                .toBodilessEntity();

        return new UploadResult(
                bucket,
                path,
                safeName,
                type,
                (long) bytes.length
        );
    }

    public byte[] download(String bucket, String objectPath) {
        validarStorageActivo();
        validarBucket(bucket);
        validarObjectPath(objectPath);

        return supabaseRestClient.get()
                .uri("/storage/v1/object/" + encodePath(bucket) + "/" + encodePath(objectPath))
                .retrieve()
                .body(byte[].class);
    }

    public void delete(String bucket, String objectPath) {
        validarStorageActivo();
        validarBucket(bucket);
        validarObjectPath(objectPath);

        String body = "[\"" + escapeJson(objectPath) + "\"]";

        supabaseRestClient.method(org.springframework.http.HttpMethod.DELETE)
                .uri("/storage/v1/object/" + encodePath(bucket))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    public String createSignedUrl(String bucket, String objectPath) {
        validarStorageActivo();
        validarBucket(bucket);
        validarObjectPath(objectPath);

        long expiresIn = properties.getStorage().getSignedUrlDurationSeconds();
        String body = "{\"expiresIn\":" + expiresIn + "}";

        String response = supabaseRestClient.post()
                .uri("/storage/v1/object/sign/" + encodePath(bucket) + "/" + encodePath(objectPath))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .retrieve()
                .body(String.class);

        if (!StringUtils.hasText(response)) {
            throw new IllegalStateException("No se pudo generar la URL firmada.");
        }

        try {
            JsonNode node = objectMapper.readTree(response);
            String signedUrl = text(node, "signedURL");
            if (!StringUtils.hasText(signedUrl)) {
                signedUrl = text(node, "signedUrl");
            }

            if (!StringUtils.hasText(signedUrl)) {
                throw new IllegalStateException("Respuesta inválida al generar URL firmada.");
            }

            String baseUrl = normalizeBaseUrl(properties.getUrl());
            if (signedUrl.startsWith("http://") || signedUrl.startsWith("https://")) {
                return signedUrl;
            }

            return baseUrl + "/storage/v1" + signedUrl;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo interpretar la respuesta de Supabase.", e);
        }
    }

    public String bucketPacientes() {
        return properties.getStorage().getBucket().getPacientes();
    }

    public String bucketCirugias() {
        return properties.getStorage().getBucket().getCirugias();
    }

    public String bucketFarmacia() {
        return properties.getStorage().getBucket().getFarmacia();
    }

    public String bucketSistema() {
        return properties.getStorage().getBucket().getSistema();
    }

    private void validarStorageActivo() {
        if (!properties.getStorage().isEnabled()) {
            throw new IllegalStateException("Supabase Storage está desactivado.");
        }
    }

    private void validarArchivo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar un archivo.");
        }

        if (file.getSize() > properties.getStorage().getMaxFileSizeBytes()) {
            throw new IllegalArgumentException("El archivo excede el tamaño máximo permitido.");
        }

        String original = file.getOriginalFilename();
        if (!StringUtils.hasText(original)) {
            throw new IllegalArgumentException("Nombre de archivo inválido.");
        }
    }

    private void validarBucket(String bucket) {
        if (!StringUtils.hasText(bucket)) {
            throw new IllegalArgumentException("Bucket inválido.");
        }
    }

    private void validarObjectPath(String objectPath) {
        if (!StringUtils.hasText(objectPath)) {
            throw new IllegalArgumentException("Ruta de archivo inválida.");
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo.", e);
        }
    }

    private String detectContentType(MultipartFile file) {
        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType)) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        return contentType.trim();
    }

    private String buildObjectPath(String folder, String originalFilename) {
        String cleanFolder = cleanFolder(folder);
        String safeName = safeFileName(originalFilename);
        String uniqueName = UUID.randomUUID() + "-" + safeName;

        if (!StringUtils.hasText(cleanFolder)) {
            return uniqueName;
        }

        return cleanFolder + "/" + uniqueName;
    }

    private String cleanFolder(String folder) {
        if (!StringUtils.hasText(folder)) {
            return "";
        }

        String value = folder.trim().replace("\\", "/");

        while (value.startsWith("/")) {
            value = value.substring(1);
        }

        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }

        return value;
    }

    private String safeFileName(String originalFilename) {
        String name = Objects.toString(originalFilename, "").trim();
        if (name.isEmpty()) {
            return "archivo";
        }

        name = name.replace("\\", "_");
        name = name.replace("/", "_");
        name = name.replace("..", "_");
        name = name.replace(":", "_");
        name = name.replace("*", "_");
        name = name.replace("?", "_");
        name = name.replace("\"", "_");
        name = name.replace("<", "_");
        name = name.replace(">", "_");
        name = name.replace("|", "_");
        name = name.replaceAll("\\s+", "_");

        return name;
    }

    private String encodePath(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%2F", "/");
    }

    private String normalizeBaseUrl(String url) {
        String value = url == null ? "" : url.trim();
        if (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode child = node.get(fieldName);
        if (child == null || child.isNull()) {
            return null;
        }
        String value = child.asText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    public record UploadResult(
            String bucket,
            String objectPath,
            String originalFilename,
            String contentType,
            Long sizeBytes
    ) {
    }
}