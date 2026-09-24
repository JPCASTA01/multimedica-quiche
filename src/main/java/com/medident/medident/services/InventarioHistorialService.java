package com.medident.medident.services;

import com.medident.medident.model.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class InventarioHistorialService {
    private final JdbcTemplate jdbc;
    public InventarioHistorialService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Fila(LocalDateTime fechaEnvio, Long ordenId, boolean requerimiento, Long requerimientoNumero,
            String medicamentoNombre, String medicamentoPresentacion, int cantidad, String personaRecibe,
            HistorialEnvioInventarioDestino destino, String usernameEnvio, boolean devoluciones, boolean protegido,
            Long solicitudId, String tipoSolicitud, String estado) {}

    @Transactional(readOnly = true)
    public Page<Fila> listar(Usuario u, String scope, int pagina) {
        var destino = InventarioSolicitudAccess.destino(scope);
        Long clinica = InventarioSolicitudAccess.validar(u, destino);
        List<Object> params = new ArrayList<>();
        params.add(clinica);
        String filtro = destino == null ? "" : " AND r.destino = ?";
        if (destino != null) params.add(destino.name());
        String requerimientos = """
            SELECT COALESCE(s.fecha, r.fecha_envio) AS fecha_envio, r.id AS orden_id, true AS requerimiento, r.id AS requerimiento_numero,
                   ('Requerimiento #' || r.id) AS medicamento_nombre, '' AS medicamento_presentacion,
                   r.cantidad_total AS cantidad, r.persona_recibe, r.destino, r.username_envio,
                   EXISTS (SELECT 1 FROM inventario_solicitud s WHERE s.clinica_id=r.clinica_id
                       AND s.requerimiento_id=r.id AND s.tipo='DEVOLUCION' AND s.estado='APROBADA') AS devoluciones,
                   EXISTS (SELECT 1 FROM inventario_solicitud s WHERE s.clinica_id=r.clinica_id
                       AND s.requerimiento_id=r.id AND s.tipo='DEVOLUCION'
                       AND s.estado IN ('PENDIENTE','APROBADA')) AS protegido,
                   s.id AS solicitud_id, s.tipo AS tipo_solicitud, 'APROBADA' AS estado
            FROM inventario_requerimiento r
            LEFT JOIN inventario_solicitud s ON s.clinica_id=r.clinica_id AND s.destino=r.destino
                AND s.requerimiento_id=r.id AND s.tipo='NUEVO_REQUERIMIENTO' AND s.estado='APROBADA'
            WHERE r.clinica_id=?
            """ + filtro;
        // PostgreSQL rewrites JDBC parameters to $n; keep UNION separate from the destination parameter.
        String sql = requerimientos + "\n" + """
            UNION ALL
            SELECT s.fecha AS fecha_envio, s.id AS orden_id, false AS requerimiento, s.requerimiento_id AS requerimiento_numero,
                   ('Solicitud #S-' || s.id) AS medicamento_nombre, '' AS medicamento_presentacion,
                   CAST(COALESCE((SELECT SUM(CASE WHEN s.estado='APROBADA' THEN i.cantidad_aprobada ELSE i.cantidad_solicitada END)
                       FROM inventario_solicitud_item i WHERE i.solicitud_id=s.id), 0) AS INTEGER) AS cantidad,
                   s.persona_recibe, s.destino, s.solicitante AS username_envio, false AS devoluciones, false AS protegido,
                   s.id AS solicitud_id, s.tipo AS tipo_solicitud, s.estado
            FROM inventario_solicitud s WHERE s.clinica_id=?
                AND (s.tipo='DEVOLUCION' OR NOT EXISTS (SELECT 1 FROM inventario_requerimiento r
                    WHERE r.id=s.requerimiento_id AND r.clinica_id=s.clinica_id AND r.destino=s.destino AND s.estado='APROBADA'))
            """;
        params.add(clinica);
        if (destino != null) {
            sql += " AND s.destino=? AND s.oculta_en_hijo=false AND s.estado<>'RECHAZADA'";
            params.add(destino.name());
        }
        if (destino == null) {
            sql += """
                UNION ALL
                SELECT fecha_envio, id AS orden_id, false AS requerimiento, NULL AS requerimiento_numero,
                       medicamento_nombre, medicamento_presentacion, cantidad, persona_recibe, destino,
                       username_envio, false AS devoluciones, false AS protegido,
                       NULL AS solicitud_id, NULL AS tipo_solicitud, 'APROBADA' AS estado
                FROM historial_envio_inventario WHERE clinica_id=?
                """;
            params.add(clinica);
        }
        long total = Objects.requireNonNull(jdbc.queryForObject("SELECT count(*) FROM (" + sql + ") h", Long.class, params.toArray()));
        int page = (int)Math.min(Math.max(0L, (long)pagina - 1), Math.max(0L, (total - 1) / 25));
        params.add(25); params.add((long)page * 25);
        var rows = jdbc.query("SELECT * FROM (" + sql + ") h ORDER BY fecha_envio DESC, orden_id DESC, requerimiento DESC, solicitud_id DESC NULLS LAST LIMIT ? OFFSET ?",
                (rs, n) -> new Fila(rs.getTimestamp("fecha_envio").toLocalDateTime(), rs.getLong("orden_id"),
                        rs.getBoolean("requerimiento"), (Long)rs.getObject("requerimiento_numero"),
                        rs.getString("medicamento_nombre"), rs.getString("medicamento_presentacion"), rs.getInt("cantidad"),
                        rs.getString("persona_recibe"), HistorialEnvioInventarioDestino.valueOf(rs.getString("destino")),
                        rs.getString("username_envio"), rs.getBoolean("devoluciones"), rs.getBoolean("protegido"),
                        (Long)rs.getObject("solicitud_id"), rs.getString("tipo_solicitud"), rs.getString("estado")), params.toArray());
        return new PageImpl<>(rows, PageRequest.of(page, 25), total);
    }
}
