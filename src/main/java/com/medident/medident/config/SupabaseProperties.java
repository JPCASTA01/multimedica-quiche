package com.medident.medident.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "supabase")
public class SupabaseProperties {

    private String url;
    private String serviceRoleKey;
    private Storage storage = new Storage();

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getServiceRoleKey() {
        return serviceRoleKey;
    }

    public void setServiceRoleKey(String serviceRoleKey) {
        this.serviceRoleKey = serviceRoleKey;
    }

    public Storage getStorage() {
        return storage;
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    public static class Storage {
        private boolean enabled = true;
        private Bucket bucket = new Bucket();
        private long maxFileSizeBytes = 10 * 1024 * 1024;
        private long signedUrlDurationSeconds = 300;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Bucket getBucket() {
            return bucket;
        }

        public void setBucket(Bucket bucket) {
            this.bucket = bucket;
        }

        public long getMaxFileSizeBytes() {
            return maxFileSizeBytes;
        }

        public void setMaxFileSizeBytes(long maxFileSizeBytes) {
            this.maxFileSizeBytes = maxFileSizeBytes;
        }

        public long getSignedUrlDurationSeconds() {
            return signedUrlDurationSeconds;
        }

        public void setSignedUrlDurationSeconds(long signedUrlDurationSeconds) {
            this.signedUrlDurationSeconds = signedUrlDurationSeconds;
        }
    }

    public static class Bucket {
        private String pacientes;
        private String cirugias;
        private String farmacia;
        private String sistema;

        public String getPacientes() {
            return pacientes;
        }

        public void setPacientes(String pacientes) {
            this.pacientes = pacientes;
        }

        public String getCirugias() {
            return cirugias;
        }

        public void setCirugias(String cirugias) {
            this.cirugias = cirugias;
        }

        public String getFarmacia() {
            return farmacia;
        }

        public void setFarmacia(String farmacia) {
            this.farmacia = farmacia;
        }

        public String getSistema() {
            return sistema;
        }

        public void setSistema(String sistema) {
            this.sistema = sistema;
        }
    }
}