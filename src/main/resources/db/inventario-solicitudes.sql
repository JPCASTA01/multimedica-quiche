CREATE TABLE IF NOT EXISTS inventario_solicitud (
 id BIGSERIAL PRIMARY KEY,
 clinica_id BIGINT NOT NULL REFERENCES clinicas(id),
 destino VARCHAR(32) NOT NULL CHECK (destino IN ('ENFERMERIA','SALA_OPERACIONES','USO_PACIENTE_INTERNO','CARRITO_ROJO')),
 tipo VARCHAR(24) NOT NULL CHECK (tipo IN ('NUEVO_REQUERIMIENTO','DEVOLUCION')),
 estado VARCHAR(24) NOT NULL CHECK (estado IN ('PENDIENTE','APROBADA','RECHAZADA')),
 solicitante VARCHAR(80) NOT NULL, persona_recibe VARCHAR(180) NOT NULL,
 aprobador VARCHAR(80), motivo VARCHAR(500),
 idempotency_key VARCHAR(36) NOT NULL UNIQUE,
 fecha TIMESTAMP NOT NULL, fecha_resolucion TIMESTAMP,
 requerimiento_id BIGINT,
 version BIGINT NOT NULL DEFAULT 0,
 CHECK (tipo <> 'DEVOLUCION' OR requerimiento_id IS NOT NULL)
);
CREATE TABLE IF NOT EXISTS inventario_solicitud_item (
 id BIGSERIAL PRIMARY KEY,
 solicitud_id BIGINT NOT NULL REFERENCES inventario_solicitud(id) ON DELETE CASCADE,
 medicamento_id BIGINT NOT NULL, nombre VARCHAR(180) NOT NULL, presentacion VARCHAR(120),
 cantidad_solicitada INTEGER NOT NULL CHECK (cantidad_solicitada > 0),
 cantidad_aprobada INTEGER CHECK (cantidad_aprobada >= 0),
 UNIQUE (solicitud_id, medicamento_id)
);
CREATE INDEX IF NOT EXISTS ix_solicitud_pendiente ON inventario_solicitud (clinica_id, estado, fecha DESC, id DESC);
ALTER TABLE inventario_solicitud ADD COLUMN IF NOT EXISTS oculta_en_hijo BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS ix_solicitud_inventario ON inventario_solicitud (clinica_id, destino, estado, fecha DESC, id DESC);
CREATE INDEX IF NOT EXISTS ix_solicitud_requerimiento ON inventario_solicitud (clinica_id, requerimiento_id, tipo, estado);
CREATE INDEX IF NOT EXISTS ix_requerimiento_destino_fecha ON inventario_requerimiento (clinica_id, destino, fecha_envio DESC, id DESC);
