package com.medident.medident.services;

import com.medident.medident.model.NominaPagoHistorial;
import com.medident.medident.model.Personal;
import com.medident.medident.repositories.NominaPagoHistorialRepository;
import com.medident.medident.repositories.PersonalRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class NominaBoletaEmailService {

    private final NominaPagoHistorialRepository historialRepository;
    private final PersonalRepository personalRepository;
    private final CorreoService correoService;
    private final NominaBoletaPdfService boletaPdfService;

    public NominaBoletaEmailService(NominaPagoHistorialRepository historialRepository,
                                    PersonalRepository personalRepository,
                                    CorreoService correoService,
                                    NominaBoletaPdfService boletaPdfService) {
        this.historialRepository = historialRepository;
        this.personalRepository = personalRepository;
        this.correoService = correoService;
        this.boletaPdfService = boletaPdfService;
    }

    public EnvioResultado enviarBoletas(LocalDate desde, LocalDate hasta) {
        List<NominaPagoHistorial> historial = historialRepository
                .findByPeriodoDesdeGreaterThanEqualAndPeriodoHastaLessThanEqualOrderByFechaConfirmacionDesc(desde, hasta);

        int enviadas = 0;
        int fallidas = 0;
        int omitidas = 0;
        List<String> errores = new ArrayList<>();

        for (NominaPagoHistorial item : historial) {
            if (item == null) {
                continue;
            }

            if (item.isBoletaEnviada()) {
                omitidas++;
                continue;
            }

            String correoDestino = resolverCorreoDesdePersonal(item);
            if (correoDestino.isBlank()) {
                omitidas++;
                errores.add(item.getPersonalNombre() + ": sin correo en base de Personal.");
                continue;
            }

            try {
                byte[] pdf = boletaPdfService.generarBoleta(item);
                String nombreAdjunto = boletaPdfService.construirNombreArchivo(item);
                String asunto = "Boleta de pago - Multimedica Quiche";
                String cuerpo = "Hola " + safe(item.getPersonalNombre()) + ",\n\n"
                        + "Adjuntamos tu boleta de pago correspondiente al periodo "
                        + item.getPeriodoDesde() + " a " + item.getPeriodoHasta() + ".\n\n"
                        + "Saludos,\nContabilidad - Multimedica Quiche";

                CorreoService.CorreoResultado envio = correoService.enviarConAdjunto(
                        correoDestino,
                        asunto,
                        cuerpo,
                        nombreAdjunto,
                        pdf,
                        "application/pdf"
                );

                if (envio.enviado()) {
                    item.setCorreo(correoDestino);
                    item.setBoletaEnviada(true);
                    historialRepository.save(item);
                    enviadas++;
                } else {
                    fallidas++;
                    errores.add(item.getPersonalNombre() + ": " + safe(envio.detalle()));
                }

            } catch (Exception ex) {
                fallidas++;
                errores.add(item.getPersonalNombre() + ": " + ex.getMessage());
            }
        }

        return new EnvioResultado(historial.size(), enviadas, fallidas, omitidas, errores);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String resolverCorreoDesdePersonal(NominaPagoHistorial item) {
        if (item == null || item.getPersonalId() == null) {
            return "";
        }
        return personalRepository.findById(item.getPersonalId())
                .map(Personal::getCorreo)
                .map(this::safe)
                .map(String::trim)
                .orElse("");
    }

    public record EnvioResultado(int totalPeriodo,
                                 int enviadas,
                                 int fallidas,
                                 int omitidas,
                                 List<String> errores) {
    }
}
