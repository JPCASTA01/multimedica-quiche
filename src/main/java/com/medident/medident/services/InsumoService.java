package com.medident.medident.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.EmHabitacionStore;
import com.medident.medident.model.GmHabitacionStore;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.model.Insumo;
import com.medident.medident.repositories.EmHabitacionStoreRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import com.medident.medident.repositories.InsumoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InsumoService {

    @org.springframework.beans.factory.annotation.Autowired
    private TrafficMeasurements traffic = TrafficMeasurements.disabled();

    private static final Duration RANKING_TTL = Duration.ofHours(6);
    private static final long CLINICA_GLOBAL_KEY = Long.MIN_VALUE;

    private final InsumoRepository insumoRepository;
    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final GmHabitacionStoreRepository gmHabitacionStoreRepository;
    private final EmHabitacionStoreRepository emHabitacionStoreRepository;
    private final ObjectMapper objectMapper;
    private final ConcurrentMap<Long, RankingCache> rankingCache = new ConcurrentHashMap<>();

    public InsumoService(InsumoRepository insumoRepository,
                         GmResumenHistoricoRepository resumenHistoricoRepository,
                         GmHabitacionStoreRepository gmHabitacionStoreRepository,
                         EmHabitacionStoreRepository emHabitacionStoreRepository,
                         ObjectMapper objectMapper) {
        this.insumoRepository = insumoRepository;
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.gmHabitacionStoreRepository = gmHabitacionStoreRepository;
        this.emHabitacionStoreRepository = emHabitacionStoreRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<Insumo> buscar(Long clinicaId, String q, int limit) {
        String query = (q == null) ? "" : q.trim();
        int safeLimit = Math.max(1, Math.min(limit, 15));

        if (!query.isEmpty() && clinicaId != null) {
            return insumoRepository.buscarActivos(
                    clinicaId,
                    query,
                    PageRequest.of(0, safeLimit)
            );
        }

        if (clinicaId == null) {
            List<Insumo> fallback = query.isEmpty()
                    ? insumoRepository.findTop10ByActivoTrueOrderByTituloAsc()
                    : insumoRepository.findTop10ByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(query);
            return fallback.stream().limit(safeLimit).toList();
        }

        List<Long> ids = rankingIds(clinicaId).stream().limit(safeLimit).toList();
        if (ids.isEmpty()) return Collections.emptyList();

        Map<Long, Insumo> porId = insumoRepository
                .findByClinica_IdAndActivoTrueAndIdIn(clinicaId, ids)
                .stream()
                .collect(Collectors.toMap(Insumo::getId, Function.identity()));

        return ids.stream().map(porId::get).filter(Objects::nonNull).toList();
    }

    private List<Long> rankingIds(Long clinicaId) {
        long key = clinicaId != null ? clinicaId : CLINICA_GLOBAL_KEY;
        Instant now = Instant.now();
        RankingCache cached = rankingCache.get(key);
        if (cached != null && now.isBefore(cached.expiresAt())) {
            traffic.rankHit(TrafficMeasurements.Source.INSUMO);
            return cached.ids();
        }

        RankingCache refreshed = rankingCache.compute(key, (ignored, current) -> {
            Instant check = Instant.now();
            if (current != null && check.isBefore(current.expiresAt())) {
                traffic.rankHit(TrafficMeasurements.Source.INSUMO);
                return current;
            }
            long metricStart = traffic.start();
            boolean refreshedOk = false;
            try {
                List<Insumo> source = clinicaId != null
                        ? insumoRepository.findByClinica_IdAndActivoTrueOrderByTituloAsc(clinicaId)
                        : insumoRepository.findByActivoTrueOrderByTituloAsc();
                List<Long> orderedIds = ordenarPorUsoDeterministico(source).stream()
                        .map(Insumo::getId)
                        .filter(Objects::nonNull)
                        .toList();
                refreshedOk = true;
                return new RankingCache(orderedIds, check.plus(RANKING_TTL));
            } finally {
                traffic.rankRefresh(TrafficMeasurements.Source.INSUMO, metricStart, refreshedOk);
            }
        });
        return refreshed.ids();
    }

    private record RankingCache(List<Long> ids, Instant expiresAt) {
    }

    @Transactional(readOnly = true)
    public Insumo obtener(Long insumoId) {
        return insumoRepository.findById(insumoId)
                .orElseThrow(() -> new IllegalArgumentException("Insumo no encontrado."));
    }

    private List<Insumo> ordenarPorUsoDeterministico(List<Insumo> source) {
        traffic.rankCatalog(TrafficMeasurements.Source.INSUMO, source == null ? 0 : source.size());
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, Long> usoPorInsumoId = new HashMap<>();
        acumularUsoDesdeHistorico(usoPorInsumoId);
        acumularUsoDesdeStore(gmHabitacionStoreRepository.findAll(), usoPorInsumoId);
        acumularUsoDesdeStore(emHabitacionStoreRepository.findAll(), usoPorInsumoId);

        List<Insumo> out = new ArrayList<>(source);
        out.sort(
                Comparator
                        .comparingLong((Insumo i) -> usoPorInsumoId.getOrDefault(i.getId(), 0L)).reversed()
                        .thenComparing(i -> tituloSeguro(i.getTitulo()))
                        .thenComparing(i -> i.getId() == null ? 0L : i.getId())
        );
        return out;
    }

    private void acumularUsoDesdeHistorico(Map<Long, Long> usoPorInsumoId) {
        LocalDateTime desde = LocalDate.now().minusMonths(18).atStartOfDay();
        LocalDateTime hasta = LocalDateTime.now();
        List<GmResumenHistorico> historicos = resumenHistoricoRepository
                .findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(desde, hasta);

        for (GmResumenHistorico row : historicos) {
            if (row == null) continue;
            traffic.rankPayload(TrafficMeasurements.Source.INSUMO, row.getInsumosDetalleJson());
            List<Map<String, Object>> items = parseJsonList(row.getInsumosDetalleJson());
            for (Map<String, Object> item : items) {
                if (item == null || item.isEmpty()) continue;
                Long id = asLong(item.get("id"));
                if (id == null) {
                    id = asLong(item.get("insumoId"));
                }
                if (id == null) continue;
                long qty = Math.max(1L, asLong(item.get("cantidad"), 1L));
                usoPorInsumoId.merge(id, qty, Long::sum);
            }
        }
    }

    private <T> void acumularUsoDesdeStore(List<T> rows, Map<Long, Long> usoPorInsumoId) {
        for (T row : rows) {
            String payload = null;
            if (row instanceof GmHabitacionStore gm) {
                payload = gm.getPayloadJson();
            } else if (row instanceof EmHabitacionStore em) {
                payload = em.getPayloadJson();
            }
            traffic.rankPayload(TrafficMeasurements.Source.INSUMO, payload);
            if (payload == null || payload.isBlank()) continue;

            try {
                Map<String, Object> root = objectMapper.readValue(payload, new TypeReference<Map<String, Object>>() {});
                Object cargosRaw = root.get("cargosExtras");
                if (!(cargosRaw instanceof List<?> cargos)) continue;

                for (Object entry : cargos) {
                    if (!(entry instanceof Map<?, ?> raw)) continue;
                    Map<String, Object> cargo = castMap(raw);
                    String tipo = asText(cargo.get("tipo"));
                    if (!"INSUMO".equalsIgnoreCase(tipo)) continue;
                    Long id = asLong(cargo.get("id"));
                    if (id == null) continue;
                    long qty = Math.max(1L, asLong(cargo.get("cantidad"), 1L));
                    usoPorInsumoId.merge(id, qty, Long::sum);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private List<Map<String, Object>> parseJsonList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            Object parsed = objectMapper.readValue(json, Object.class);
            return normalizeJsonList(parsed);
        } catch (Exception ex) {
            try {
                String unwrapped = objectMapper.readValue(json, String.class);
                Object parsed = objectMapper.readValue(unwrapped, Object.class);
                return normalizeJsonList(parsed);
            } catch (Exception ignored) {
                return Collections.emptyList();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeJsonList(Object parsed) {
        if (parsed == null) {
            return Collections.emptyList();
        }

        if (parsed instanceof List<?> list) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    out.add(castMap(map));
                } else if (entry instanceof String str) {
                    try {
                        Object nested = objectMapper.readValue(str, Object.class);
                        out.addAll(normalizeJsonList(nested));
                    } catch (Exception ignored) {
                    }
                }
            }
            return out;
        }

        if (parsed instanceof Map<?, ?> map) {
            Map<String, Object> casted = castMap(map);
            for (String key : List.of("items", "detalle", "detalles", "lista", "data")) {
                Object nested = casted.get(key);
                if (nested != null) {
                    return normalizeJsonList(nested);
                }
            }
            return List.of(casted);
        }

        if (parsed instanceof String str) {
            try {
                Object nested = objectMapper.readValue(str, Object.class);
                return normalizeJsonList(nested);
            } catch (Exception ignored) {
                return Collections.emptyList();
            }
        }

        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> raw) {
        return (Map<String, Object>) raw;
    }

    private String tituloSeguro(String value) {
        return Objects.toString(value, "").trim().toLowerCase();
    }

    private String asText(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }

    private Long asLong(Object value) {
        return asLong(value, null);
    }

    private Long asLong(Object value, Long fallback) {
        if (value == null) return fallback;
        try {
            if (value instanceof Number n) {
                return n.longValue();
            }
            String txt = String.valueOf(value).trim();
            if (txt.isEmpty()) return fallback;
            return Long.parseLong(txt);
        } catch (Exception ex) {
            return fallback;
        }
    }
}
