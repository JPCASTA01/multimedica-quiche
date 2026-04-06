package com.medident.medident.services;

import com.medident.medident.model.NominaPagoHistorial;
import com.medident.medident.model.Personal;
import com.medident.medident.repositories.NominaPagoHistorialRepository;
import com.medident.medident.repositories.PersonalRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ContabilidadNominaService {

    private final PersonalRepository personalRepository;
    private final NominaPagoHistorialRepository nominaPagoHistorialRepository;

    public ContabilidadNominaService(PersonalRepository personalRepository,
                                     NominaPagoHistorialRepository nominaPagoHistorialRepository) {
        this.personalRepository = personalRepository;
        this.nominaPagoHistorialRepository = nominaPagoHistorialRepository;
    }

    public NominaVista cargarVista(LocalDate desde, LocalDate hasta) {
        List<Personal> personalActivo = personalRepository.findByActivoTrueOrderByNombreAsc();
        List<NominaPersonaPreview> preview = new ArrayList<>();

        for (Personal personal : personalActivo) {
            preview.add(construirPreview(personal, AjusteNomina.vacio()));
        }

        List<NominaPagoHistorial> historial = nominaPagoHistorialRepository
                .findByPeriodoDesdeGreaterThanEqualAndPeriodoHastaLessThanEqualOrderByFechaConfirmacionDesc(desde, hasta);

        if (historial.isEmpty()) {
            historial = nominaPagoHistorialRepository.findTop200ByOrderByFechaConfirmacionDesc();
        }

        BigDecimal totalPreview = preview.stream()
                .map(NominaPersonaPreview::totalNeto)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new NominaVista(preview, historial, totalPreview);
    }

    public ConfirmacionResultado confirmarNomina(LocalDate desde,
                                                 LocalDate hasta,
                                                 Map<Long, AjusteNomina> ajustesPorPersonal) {
        if (ajustesPorPersonal == null || ajustesPorPersonal.isEmpty()) {
            return new ConfirmacionResultado(0, BigDecimal.ZERO);
        }

        Map<Long, Personal> personalMap = new LinkedHashMap<>();
        for (Personal personal : personalRepository.findAllById(ajustesPorPersonal.keySet())) {
            if (personal != null && personal.isActivo()) {
                personalMap.put(personal.getId(), personal);
            }
        }

        List<NominaPagoHistorial> guardar = new ArrayList<>();
        BigDecimal totalGeneral = BigDecimal.ZERO;

        for (Map.Entry<Long, AjusteNomina> entry : ajustesPorPersonal.entrySet()) {
            Personal personal = personalMap.get(entry.getKey());
            if (personal == null) {
                continue;
            }

            NominaPersonaPreview preview = construirPreview(personal, entry.getValue());
            NominaPagoHistorial historial = new NominaPagoHistorial();
            historial.setPersonalId(personal.getId());
            historial.setPersonalNombre(personal.getNombre());
            historial.setCorreo(personal.getCorreo());
            historial.setPuesto(personal.getPuesto());
            historial.setPeriodoDesde(desde);
            historial.setPeriodoHasta(hasta);
            historial.setFechaConfirmacion(LocalDateTime.now());
            historial.setSueldoBase(preview.sueldoBase());
            historial.setBono(preview.bono());
            historial.setHorasExtra(preview.horasExtra());
            historial.setDescuentos(preview.descuentos());
            historial.setTurnosPagados(preview.turnosPagados());
            historial.setMontoPorTurno(preview.montoPorTurno());
            historial.setMetodoCalculo(preview.metodoCalculo());
            historial.setTotalNeto(preview.totalNeto());
            historial.setBoletaEnviada(false);

            guardar.add(historial);
            totalGeneral = totalGeneral.add(preview.totalNeto());
        }

        nominaPagoHistorialRepository.saveAll(guardar);
        return new ConfirmacionResultado(guardar.size(), totalGeneral);
    }

    public int marcarBoletasComoEnviadas(LocalDate desde, LocalDate hasta) {
        List<NominaPagoHistorial> historial = nominaPagoHistorialRepository
                .findByPeriodoDesdeGreaterThanEqualAndPeriodoHastaLessThanEqualOrderByFechaConfirmacionDesc(desde, hasta);

        int actualizados = 0;
        for (NominaPagoHistorial item : historial) {
            if (!item.isBoletaEnviada()) {
                item.setBoletaEnviada(true);
                actualizados++;
            }
        }

        if (actualizados > 0) {
            nominaPagoHistorialRepository.saveAll(historial);
        }

        return actualizados;
    }

    public NominaPersonaPreview construirPreview(Personal personal, AjusteNomina ajusteRaw) {
        AjusteNomina ajuste = ajusteRaw == null ? AjusteNomina.vacio() : ajusteRaw;
        BigDecimal salarioMensual = safe(personal.getSalarioMensual());
        BigDecimal montoTurno = safe(personal.getSalarioPorTurno());
        int turnosPagados = Math.max(0, ajuste.turnosPagados());

        BigDecimal sueldoBase = salarioMensual.add(montoTurno.multiply(BigDecimal.valueOf(turnosPagados)));
        BigDecimal bono = safe(ajuste.bono());
        BigDecimal horasExtra = safe(ajuste.horasExtra());
        BigDecimal descuentos = safe(ajuste.descuentos());

        BigDecimal total = sueldoBase.add(bono).add(horasExtra).subtract(descuentos);
        if (total.compareTo(BigDecimal.ZERO) < 0) {
            total = BigDecimal.ZERO;
        }

        String metodo;
        boolean tieneMensual = salarioMensual.compareTo(BigDecimal.ZERO) > 0;
        boolean tieneTurno = montoTurno.compareTo(BigDecimal.ZERO) > 0;
        if (tieneMensual && tieneTurno) {
            metodo = "MIXTO";
        } else if (tieneTurno) {
            metodo = "POR_TURNO";
        } else {
            metodo = "MENSUAL";
        }

        return new NominaPersonaPreview(
                personal.getId(),
                personal.getNombre(),
                personal.getCorreo(),
                personal.getPuesto(),
                personal.getEdadCalculada(),
                redondear(sueldoBase),
                redondear(salarioMensual),
                redondear(montoTurno),
                turnosPagados,
                redondear(bono),
                redondear(horasExtra),
                redondear(descuentos),
                redondear(total),
                metodo
        );
    }

    public BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal redondear(BigDecimal value) {
        return safe(value).setScale(2, RoundingMode.HALF_UP);
    }

    public LocalDate normalizeDesde(String raw, LocalDate fallback) {
        try {
            if (raw == null || raw.isBlank()) return fallback;
            return LocalDate.parse(raw.trim());
        } catch (Exception ex) {
            return fallback;
        }
    }

    public LocalDate normalizeHasta(String raw, LocalDate fallback, LocalDate desde) {
        LocalDate parsed = normalizeDesde(raw, fallback);
        if (parsed.isBefore(desde)) {
            return desde;
        }
        return parsed;
    }

    public List<NominaPagoHistorial> historialPorConfirmacion(LocalDate desde, LocalDate hasta) {
        return nominaPagoHistorialRepository.findByFechaConfirmacionBetweenOrderByFechaConfirmacionDesc(
                desde.atStartOfDay(),
                hasta.atTime(LocalTime.MAX)
        );
    }

    public record AjusteNomina(BigDecimal bono, BigDecimal horasExtra, BigDecimal descuentos, int turnosPagados) {
        public static AjusteNomina vacio() {
            return new AjusteNomina(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0);
        }
    }

    public record NominaPersonaPreview(
            Long personalId,
            String nombre,
            String correo,
            String puesto,
            Integer edad,
            BigDecimal sueldoBase,
            BigDecimal salarioMensual,
            BigDecimal montoPorTurno,
            int turnosPagados,
            BigDecimal bono,
            BigDecimal horasExtra,
            BigDecimal descuentos,
            BigDecimal totalNeto,
            String metodoCalculo
    ) {
    }

    public record NominaVista(
            List<NominaPersonaPreview> preview,
            List<NominaPagoHistorial> historial,
            BigDecimal totalPreview
    ) {
    }

    public record ConfirmacionResultado(int registros, BigDecimal totalGeneral) {
    }
}
