package com.medident.medident.services;

import com.medident.medident.model.Doctor;
import com.medident.medident.repositories.DoctorRepository;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class HonorarioDoctorMatcherService {

    private final DoctorRepository doctorRepository;

    public HonorarioDoctorMatcherService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    public MatchResult buscarCoincidencias(String nombreManual) {
        String nombreNormalizado = normalizarTextoComparacion(nombreManual);
        if (nombreNormalizado == null) {
            return new MatchResult(MatchType.NONE, null, List.of());
        }

        List<DoctorMatch> coincidenciasExactas = new ArrayList<>();
        List<DoctorMatch> coincidenciasParciales = new ArrayList<>();
        for (Doctor doctor : doctorRepository.findByActivoTrueOrderByNombreAsc()) {
            if (doctor == null || doctor.getId() == null) continue;

            String doctorNormalizado = normalizarTextoComparacion(doctor.getNombre());
            if (doctorNormalizado == null) {
                continue;
            }

            DoctorMatch candidato = new DoctorMatch(
                    doctor.getId(),
                    trimOrNull(doctor.getNombre()),
                    trimOrNull(doctor.getEspecialidad())
            );

            if (doctorNormalizado.equals(nombreNormalizado)) {
                coincidenciasExactas.add(candidato);
                continue;
            }

            if (esCoincidenciaParcialSegura(nombreNormalizado, doctorNormalizado)) {
                coincidenciasParciales.add(candidato);
            }
        }

        if (!coincidenciasExactas.isEmpty()) {
            return buildResult(coincidenciasExactas);
        }
        if (!coincidenciasParciales.isEmpty()) {
            return buildResult(coincidenciasParciales);
        }
        return new MatchResult(MatchType.NONE, null, List.of());
    }

    private MatchResult buildResult(List<DoctorMatch> coincidencias) {
        if (coincidencias == null || coincidencias.isEmpty()) {
            return new MatchResult(MatchType.NONE, null, List.of());
        }
        if (coincidencias.size() == 1) {
            DoctorMatch doctor = coincidencias.get(0);
            return new MatchResult(MatchType.UNIQUE, doctor, List.of(doctor));
        }
        return new MatchResult(MatchType.MULTIPLE, null, List.copyOf(coincidencias));
    }

    private boolean esCoincidenciaParcialSegura(String nombreManualNormalizado, String doctorNormalizado) {
        if (nombreManualNormalizado == null || doctorNormalizado == null) {
            return false;
        }

        if (nombreManualNormalizado.length() < 4) {
            return false;
        }

        if (doctorNormalizado.startsWith(nombreManualNormalizado + " ")) {
            return true;
        }
        if (doctorNormalizado.contains(" " + nombreManualNormalizado + " ")) {
            return true;
        }
        if (doctorNormalizado.endsWith(" " + nombreManualNormalizado)) {
            return true;
        }

        return doctorNormalizado.contains(nombreManualNormalizado);
    }

    private String normalizarTextoComparacion(String valor) {
        String limpio = trimOrNull(valor);
        if (limpio == null) {
            return null;
        }

        String normalizado = Normalizer.normalize(limpio, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("^(dr|dra|doctor|doctora)\\s+", "")
                .replaceAll("\\s+", " ")
                .trim();

        return normalizado.isBlank() ? null : normalizado;
    }

    private String trimOrNull(String valor) {
        if (valor == null) return null;
        String limpio = valor.trim().replaceAll("\\s+", " ");
        return limpio.isBlank() ? null : limpio;
    }

    public enum MatchType {
        NONE,
        UNIQUE,
        MULTIPLE
    }

    public record DoctorMatch(
            Long id,
            String nombre,
            String especialidad
    ) {}

    public record MatchResult(
            MatchType type,
            DoctorMatch doctor,
            List<DoctorMatch> coincidencias
    ) {}
}
