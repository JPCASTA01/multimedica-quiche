package com.medident.medident.services;

import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.NotaOperatoriaCuenta;
import com.medident.medident.model.NotaOperatoriaCuentaDocumento;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaDocumentoRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaEntryRepository;
import com.medident.medident.repositories.NotaOperatoriaCuentaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class NotaOperatoriaCuentaService {

    private final NotaOperatoriaCuentaRepository cuentaRepository;
    private final NotaOperatoriaCuentaEntryRepository entryRepository;
    private final NotaOperatoriaCuentaDocumentoRepository documentoRepository;
    private final CalProcedimientoRepository procedimientoRepository;
    private final ClinicaRepository clinicaRepository;

    public NotaOperatoriaCuentaService(
            NotaOperatoriaCuentaRepository cuentaRepository,
            NotaOperatoriaCuentaEntryRepository entryRepository,
            NotaOperatoriaCuentaDocumentoRepository documentoRepository,
            CalProcedimientoRepository procedimientoRepository,
            ClinicaRepository clinicaRepository
    ) {
        this.cuentaRepository = cuentaRepository;
        this.entryRepository = entryRepository;
        this.documentoRepository = documentoRepository;
        this.procedimientoRepository = procedimientoRepository;
        this.clinicaRepository = clinicaRepository;
    }

    public NotaOperatoriaCuenta ensureCuentaActiva(Long clinicaId, GmHabitacion habitacion) {
        if (clinicaId == null || habitacion == null || habitacion.getId() == null) {
            throw new IllegalArgumentException("Habitacion o clinica invalida para notas operatorias.");
        }

        String cuentaUuid = clean(habitacion.getCuentaActivaUuid());
        if (cuentaUuid == null) {
            throw new IllegalArgumentException("La habitacion no tiene cuenta activa para notas operatorias.");
        }

        Optional<NotaOperatoriaCuenta> existing = cuentaRepository
                .findTopByClinica_IdAndHabitacionIdAndCuentaActivaUuidAndFinalizadaFalseOrderByCreatedAtDesc(
                        clinicaId,
                        habitacion.getId(),
                        cuentaUuid
                );
        if (existing.isPresent()) {
            return existing.get();
        }

        Clinica clinica = clinicaRepository.findById(clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("Clinica no encontrada para crear notas."));

        NotaOperatoriaCuenta cuenta = new NotaOperatoriaCuenta();
        cuenta.setClinica(clinica);
        cuenta.setHabitacionId(habitacion.getId());
        cuenta.setCuentaActivaUuid(cuentaUuid);
        cuenta.setFinalizada(false);
        cuenta.setCreatedAt(LocalDateTime.now());
        cuenta.setUpdatedAt(LocalDateTime.now());
        return cuentaRepository.save(cuenta);
    }

    public void enlazarProcedimientoPorHabitacion(Long clinicaId, GmHabitacion habitacion, CalProcedimiento procedimiento) {
        if (procedimiento == null || procedimiento.getId() == null || procedimiento.getNotaOperatoriaCuentaId() != null) {
            return;
        }
        NotaOperatoriaCuenta cuenta = ensureCuentaActiva(clinicaId, habitacion);
        procedimiento.setNotaOperatoriaCuentaId(cuenta.getId());
        procedimientoRepository.save(procedimiento);

        if (cuenta.getCirugiaPrincipalId() == null) {
            cuenta.setCirugiaPrincipalId(procedimiento.getId());
            cuenta.setUpdatedAt(LocalDateTime.now());
            cuentaRepository.save(cuenta);
        }
    }

    public Optional<NotaOperatoriaCuenta> findCuentaByIdAndClinica(Long cuentaId, Long clinicaId) {
        if (cuentaId == null || clinicaId == null) return Optional.empty();
        return cuentaRepository.findByIdAndClinica_Id(cuentaId, clinicaId);
    }

    public Optional<NotaOperatoriaCuenta> findCuentaActivaByHabitacion(Long clinicaId, GmHabitacion habitacion) {
        if (clinicaId == null || habitacion == null || habitacion.getId() == null) return Optional.empty();
        String uuid = clean(habitacion.getCuentaActivaUuid());
        if (uuid == null) return Optional.empty();
        return cuentaRepository.findTopByClinica_IdAndHabitacionIdAndCuentaActivaUuidAndFinalizadaFalseOrderByCreatedAtDesc(
                clinicaId,
                habitacion.getId(),
                uuid
        );
    }

    public void finalizarCuenta(Long clinicaId, GmHabitacion habitacion) {
        Optional<NotaOperatoriaCuenta> cuentaOpt = findCuentaActivaByHabitacion(clinicaId, habitacion);
        if (cuentaOpt.isEmpty()) {
            return;
        }

        NotaOperatoriaCuenta cuenta = cuentaOpt.get();
        cuenta.setFinalizada(true);
        cuenta.setFinalizadaAt(LocalDateTime.now());
        cuenta.setUpdatedAt(LocalDateTime.now());
        cuentaRepository.save(cuenta);

        if (cuenta.getCirugiaPrincipalId() == null) {
            return;
        }

        procedimientoRepository.findByIdAndClinica_Id(cuenta.getCirugiaPrincipalId(), clinicaId)
                .ifPresent(p -> {
                    p.setDxPreOp(cuenta.getDxPreOp());
                    p.setDxPostOp(cuenta.getDxPostOp());
                    p.setPosicionPaciente(cuenta.getPosicionPaciente());
                    p.setIncisionCirugia(cuenta.getIncisionCirugia());
                    p.setNotaProcedimiento(cuenta.getNotaProcedimiento());
                    p.setNotaHallazgos(cuenta.getNotaHallazgos());
                    p.setNotaCierre(cuenta.getNotaCierre());
                    p.setNotaComplicaciones(cuenta.getNotaComplicaciones());
                    p.setNotaEvolucion(cuenta.getNotaEvolucion());
                    p.setEquipoCirujano(cuenta.getEquipoCirujano());
                    p.setEquipoAyudante(cuenta.getEquipoAyudante());
                    p.setEquipoAnestesiologo(cuenta.getEquipoAnestesiologo());
                    p.setEquipoInstrumentista(cuenta.getEquipoInstrumentista());
                    p.setEquipoCirculante(cuenta.getEquipoCirculante());
                    p.setCirujano(firstTeamMember(cuenta.getEquipoCirujano()));
                    p.setPrimerAyudante(firstTeamMember(cuenta.getEquipoAyudante()));
                    p.setAnestesiologo(firstTeamMember(cuenta.getEquipoAnestesiologo()));
                    p.setEnfermeria(firstTeamMember(cuenta.getEquipoInstrumentista()));
                    p.setNotaOperatoriaCuentaId(cuenta.getId());
                    procedimientoRepository.save(p);
                });
    }

    public void actualizarDraft(
            NotaOperatoriaCuenta cuenta,
            String dxPreOp,
            String dxPostOp,
            String posicionPaciente,
            String incisionCirugia,
            String notaProcedimiento,
            String notaHallazgos,
            String notaCierre,
            String notaComplicaciones,
            String notaEvolucion,
            String equipoCirujano,
            String equipoAyudante,
            String equipoAnestesiologo,
            String equipoInstrumentista,
            String equipoCirculante
    ) {
        if (cuenta == null) return;
        cuenta.setDxPreOp(dxPreOp);
        cuenta.setDxPostOp(dxPostOp);
        cuenta.setPosicionPaciente(posicionPaciente);
        cuenta.setIncisionCirugia(incisionCirugia);
        cuenta.setNotaProcedimiento(notaProcedimiento);
        cuenta.setNotaHallazgos(notaHallazgos);
        cuenta.setNotaCierre(notaCierre);
        cuenta.setNotaComplicaciones(notaComplicaciones);
        cuenta.setNotaEvolucion(notaEvolucion);
        cuenta.setEquipoCirujano(equipoCirujano);
        cuenta.setEquipoAyudante(equipoAyudante);
        cuenta.setEquipoAnestesiologo(equipoAnestesiologo);
        cuenta.setEquipoInstrumentista(equipoInstrumentista);
        cuenta.setEquipoCirculante(equipoCirculante);
        cuenta.setUpdatedAt(LocalDateTime.now());
        cuentaRepository.save(cuenta);
    }

    private String firstTeamMember(String raw) {
        String clean = clean(raw);
        if (clean == null) {
            return null;
        }
        int line = clean.indexOf('\n');
        return line < 0 ? clean : clean.substring(0, line).trim();
    }

    public void eliminarCascade(Long cuentaId) {
        if (cuentaId == null) return;
        entryRepository.deleteByCuenta_Id(cuentaId);
        for (NotaOperatoriaCuentaDocumento doc : documentoRepository.findByCuenta_IdOrderByUploadedAtDesc(cuentaId)) {
            documentoRepository.delete(doc);
        }
    }

    private String clean(String v) {
        if (v == null) return null;
        String out = v.trim();
        return out.isEmpty() ? null : out;
    }
}
