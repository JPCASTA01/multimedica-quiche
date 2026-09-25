package com.medident.medident.services;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmHabitacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Traslada la cuenta sin devolver ni volver a descontar sus consumos. */
@Service
public class EmergenciaEncamamientoService {
    private final EmergenciaHabitacionService emergencia;
    private final GmHabitacionService gastosMedicos;
    private final ObjectMapper mapper;
    private final TransactionTemplate transaction;

    public EmergenciaEncamamientoService(EmergenciaHabitacionService emergencia,
                                        GmHabitacionService gastosMedicos,
                                        ObjectMapper mapper,
                                        PlatformTransactionManager transactionManager) {
        this.emergencia = emergencia;
        this.gastosMedicos = gastosMedicos;
        this.mapper = mapper.copy().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        this.transaction = new TransactionTemplate(transactionManager);
    }

    public synchronized EmHabitacion trasladar(Long emergenciaId, Long destinoId) {
        // Mantener la exclusión hasta confirmar el commit, también ante doble envío.
        synchronized (gastosMedicos) {
            EmHabitacion origen = emergencia.prepararEncamamiento(emergenciaId);
            if (origen.getEstado() != EmHabitacion.Estado.OCUPADA) {
                throw new IllegalStateException("Solo se puede trasladar una cuenta ocupada de Emergencia.");
            }
            GmHabitacion destino = gastosMedicos.getOrThrow(destinoId);
            if (destino.getEstado() != GmHabitacion.Estado.DISPONIBLE) {
                throw new IllegalStateException("La habitación de gastos médicos seleccionada no está disponible.");
            }
            EmHabitacion origenAntes = copiar(origen, EmHabitacion.class);
            GmHabitacion destinoAntes = copiar(destino, GmHabitacion.class);
            try {
                transaction.executeWithoutResult(status -> {
                    gastosMedicos.recibirDesdeEmergencia(destinoId, origenAntes);
                    emergencia.limpiarSinDevolverStock(emergenciaId);
                });
                return origenAntes;
            } catch (RuntimeException ex) {
                // Los mapas no participan en la transacción de JPA: restaurar ambos.
                emergencia.restaurarEnMemoriaTrasRollback(origenAntes);
                gastosMedicos.restaurarEnMemoriaTrasEncamamiento(destinoAntes);
                throw ex;
            }
        }
    }

    private <T> T copiar(T source, Class<T> type) {
        return mapper.convertValue(source, type);
    }
}
