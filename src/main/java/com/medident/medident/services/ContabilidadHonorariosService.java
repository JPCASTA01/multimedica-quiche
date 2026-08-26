package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.Doctor;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ContabilidadHonorariosService {

    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final DoctorRepository doctorRepository;
    private final ObjectMapper objectMapper;

    public ContabilidadHonorariosService(
            GmResumenHistoricoRepository resumenHistoricoRepository,
            DoctorRepository doctorRepository,
            ObjectMapper objectMapper
    ) {
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.doctorRepository = doctorRepository;
        this.objectMapper = objectMapper;
    }

    public ReporteResultado generarReporte(
            LocalDate desde,
            LocalDate hasta,
            String rol,
            Long doctorId
    ) {
        LocalDate from = (desde == null ? LocalDate.now() : desde);
        LocalDate to = (hasta == null ? from : hasta);
        if (to.isBefore(from)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }

        String rolFiltro = normalizeText(rol);
        boolean filtrarRol = rolFiltro != null && !"TODOS".equalsIgnoreCase(rolFiltro);
        boolean filtrarDoctor = doctorId != null;

        LocalDateTime desdeDt = from.atStartOfDay();
        LocalDateTime hastaDt = to.plusDays(1).atStartOfDay().minusNanos(1);

        List<GmResumenHistorico> resumenes =
                resumenHistoricoRepository.findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(desdeDt, hastaDt);

        List<Doctor> doctoresCatalogo = doctorRepository.findAllByOrderByNombreAsc().stream()
                .filter(d -> d != null && d.getId() != null)
                .toList();
        Map<Long, Doctor> doctoresPorId = doctoresCatalogo.stream()
                .collect(Collectors.toMap(Doctor::getId, Function.identity(), (a, b) -> a));

        List<HonorarioFila> baseFilas = new ArrayList<>();
        LinkedHashSet<String> rolesDisponibles = new LinkedHashSet<>();
        for (Doctor doctor : doctoresCatalogo) {
            String rolDoctor = normalizeText(doctor.getEspecialidad());
            if (rolDoctor != null) {
                rolesDisponibles.add(rolDoctor);
            }
        }

        for (GmResumenHistorico resumen : resumenes) {
            if (resumen == null) continue;

            String modulo = isCirugiaMenor(resumen.getHabitacionId())
                    ? "Cirugía Menor"
                    : (isEmergencia(resumen.getHabitacionId()) ? "Emergencia" : "Gastos Médicos");

            List<Map<String, Object>> honorarios = readJsonList(resumen.getHonorariosDetalleJson());
            for (Map<String, Object> h : honorarios) {
                if (h == null || h.isEmpty()) continue;

                Long hDoctorId = asLong(h.get("doctorId"));
                String origen = normalizeText(firstText(h, "origen", "source", "tipoOrigen"));
                boolean esVinculadoBd = "BASE_DOCTORES".equalsIgnoreCase(origen) || hDoctorId != null;
                if (!esVinculadoBd) continue;

                String doctorNombreHistorico = normalizeText(firstText(h, "doctorNombre", "doctor", "nombre", "medico"));
                String cargoHistorico = normalizeText(firstText(h, "cargo", "rol", "especialidad", "puesto"));
                String doctorNombreBd = null;
                String cargoDoctorBd = null;
                if (hDoctorId != null) {
                    Doctor doctorBd = doctoresPorId.get(hDoctorId);
                    if (doctorBd != null) {
                        doctorNombreBd = normalizeText(doctorBd.getNombre());
                        cargoDoctorBd = normalizeText(doctorBd.getEspecialidad());
                    }
                }
                String doctorNombre = (doctorNombreBd != null) ? doctorNombreBd : doctorNombreHistorico;
                String cargo = (cargoDoctorBd != null) ? cargoDoctorBd : cargoHistorico;
                BigDecimal monto = asBigDecimal(h.get("monto"));
                if (monto.compareTo(BigDecimal.ZERO) <= 0) continue;

                if (cargo != null) {
                    rolesDisponibles.add(cargo);
                }

                HonorarioFila fila = new HonorarioFila(
                        resumen.getFechaFinalizacion(),
                        modulo,
                        normalizeText(resumen.getHabitacionNombre()),
                        normalizeText(resumen.getPacienteNombre()),
                        hDoctorId,
                        doctorNombre,
                        cargo,
                        monto,
                        origen == null ? "BASE_DOCTORES" : origen,
                        normalizeText(resumen.getResumenUuid())
                );
                baseFilas.add(fila);
            }
        }

        List<HonorarioFila> filas = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (HonorarioFila fila : baseFilas) {
            if (fila == null) continue;
            if (filtrarRol) {
                String cargo = normalizeText(fila.cargo());
                if (cargo == null || !cargo.equalsIgnoreCase(rolFiltro)) {
                    continue;
                }
            }
            if (filtrarDoctor) {
                if (fila.doctorId() == null || !doctorId.equals(fila.doctorId())) {
                    continue;
                }
            }
            filas.add(fila);
            total = total.add(fila.monto() == null ? BigDecimal.ZERO : fila.monto());
        }

        filas.sort(Comparator
                .comparing(HonorarioFila::fecha, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(x -> x.doctorNombre() == null ? "" : x.doctorNombre(), String.CASE_INSENSITIVE_ORDER));

        List<String> rolesList = new ArrayList<>(rolesDisponibles);
        rolesList.sort(String.CASE_INSENSITIVE_ORDER);

        List<DoctorFiltro> doctores = doctoresCatalogo.stream()
                .map(d -> new DoctorFiltro(
                        d.getId(),
                        normalizeText(d.getNombre()),
                        normalizeText(d.getEspecialidad())
                ))
                .toList();

        return new ReporteResultado(
                filas,
                total,
                rolesList,
                doctores,
                from,
                to,
                rolFiltro,
                doctorId
        );
    }

    private boolean isEmergencia(Long habitacionId) {
        return habitacionId != null
                && habitacionId >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET
                && habitacionId < CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET;
    }

    private boolean isCirugiaMenor(Long habitacionId) {
        return habitacionId != null && habitacionId >= CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET;
    }

    private String firstText(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            String value = normalizeText(row.get(key) == null ? null : String.valueOf(row.get(key)));
            if (value != null) return value;
        }
        return null;
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        try {
            String raw = String.valueOf(value).trim()
                    .replace("Q.", "")
                    .replace("Q", "")
                    .replace(",", "");
            if (raw.isEmpty()) return BigDecimal.ZERO;
            return new BigDecimal(raw);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private Long asLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        try {
            String raw = String.valueOf(value).trim().replace(",", "");
            if (raw.isEmpty()) return null;
            return new BigDecimal(raw).longValue();
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeText(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }

    private List<Map<String, Object>> readJsonList(String json) {
        try {
            String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
            Object parsed = objectMapper.readValue(source, Object.class);
            return normalizeJsonList(parsed);
        } catch (Exception ex) {
            try {
                String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
                String unwrapped = objectMapper.readValue(source, String.class);
                Object parsed = objectMapper.readValue(unwrapped, Object.class);
                return normalizeJsonList(parsed);
            } catch (Exception ignored) {
                return new ArrayList<>();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeJsonList(Object parsed) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (parsed == null) return out;

        if (parsed instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    out.add((Map<String, Object>) map);
                } else if (entry instanceof String str) {
                    try {
                        Object nested = objectMapper.readValue(str, Object.class);
                        if (nested instanceof Map<?, ?> nestedMap) {
                            out.add((Map<String, Object>) nestedMap);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            return out;
        }

        if (parsed instanceof Map<?, ?> map) {
            Object possibleList = null;
            for (String key : List.of("items", "detalle", "detalles", "lista", "data")) {
                if (map.containsKey(key)) {
                    possibleList = map.get(key);
                    break;
                }
            }
            if (possibleList != null) {
                return normalizeJsonList(possibleList);
            }
            out.add((Map<String, Object>) map);
            return out;
        }

        if (parsed instanceof String str) {
            try {
                Object nested = objectMapper.readValue(str, Object.class);
                return normalizeJsonList(nested);
            } catch (Exception ignored) {
                return out;
            }
        }

        return out;
    }

    public record DoctorFiltro(
            Long id,
            String nombre,
            String rol
    ) {}

    public record HonorarioFila(
            LocalDateTime fecha,
            String modulo,
            String habitacionNombre,
            String pacienteNombre,
            Long doctorId,
            String doctorNombre,
            String cargo,
            BigDecimal monto,
            String origen,
            String resumenUuid
    ) {}

    public record ReporteResultado(
            List<HonorarioFila> filas,
            BigDecimal total,
            List<String> rolesDisponibles,
            List<DoctorFiltro> doctoresDisponibles,
            LocalDate desde,
            LocalDate hasta,
            String rolSeleccionado,
            Long doctorIdSeleccionado
    ) {}
}
