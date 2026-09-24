package com.medident.medident.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class GmHabitacion {

    public enum Estado {
        DISPONIBLE,
        OCUPADA,
        FINALIZADA
    }

    public enum TipoCargoExtra {
        INSUMO,
        LABORATORIO
    }

    public static class CargoExtra {
        private Long id;
        private TipoCargoExtra tipo;
        private String nombre;
        private String descripcion;
        private Integer cantidad = 1;
        private BigDecimal precioUnitario = BigDecimal.ZERO;
        private BigDecimal subtotal = BigDecimal.ZERO;
        private LocalDateTime fechaAgregado;
        private String usuarioRegistro;

        public String getUsuarioRegistro() { return usuarioRegistro; }
        public void setUsuarioRegistro(String usuarioRegistro) { this.usuarioRegistro = usuarioRegistro; }

        public CargoExtra() {
        }

        public CargoExtra(Long id, TipoCargoExtra tipo, String nombre, String descripcion,
                          Integer cantidad, BigDecimal precioUnitario) {
            this.id = id;
            this.tipo = tipo;
            this.nombre = clean(nombre);
            this.descripcion = clean(descripcion);
            this.cantidad = safeCantidad(cantidad);
            this.precioUnitario = nz(precioUnitario);
            recalcularSubtotal();
        }

        public void recalcularSubtotal() {
            this.subtotal = nz(this.precioUnitario).multiply(BigDecimal.valueOf(safeCantidad(this.cantidad)));
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public TipoCargoExtra getTipo() { return tipo; }
        public void setTipo(TipoCargoExtra tipo) { this.tipo = tipo; }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = clean(nombre); }

        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = clean(descripcion); }

        public Integer getCantidad() { return cantidad; }
        public void setCantidad(Integer cantidad) {
            this.cantidad = safeCantidad(cantidad);
            recalcularSubtotal();
        }

        public BigDecimal getPrecioUnitario() { return precioUnitario; }
        public void setPrecioUnitario(BigDecimal precioUnitario) {
            this.precioUnitario = nz(precioUnitario);
            recalcularSubtotal();
        }

        public BigDecimal getSubtotal() {
            recalcularSubtotal();
            return subtotal;
        }

        public void setSubtotal(BigDecimal subtotal) {
            this.subtotal = nz(subtotal);
        }

        public LocalDateTime getFechaAgregado() { return fechaAgregado; }
        public void setFechaAgregado(LocalDateTime fechaAgregado) { this.fechaAgregado = fechaAgregado; }
    }

    private Long id;
    private String nombre;
    private Integer numeroHabitacion;
    private String aliasHabitacion;
    private Boolean mostrarBotonEliminarEnLista = Boolean.FALSE;

    private Estado estado = Estado.DISPONIBLE;

    // =========================
    // PACIENTE
    // =========================
    private String pacienteNombre;
    private String pacienteNombres;
    private String pacienteApellidos;
    private Integer pacienteEdad;
    private Integer pacienteEdadMeses;
    private String pacienteDpi;
    private String pacienteCorreo;
    private String pacienteTelefono;

    // Diagnóstico (en UI)
    private String tituloProcedimiento;

    private String doctorAsignado;

    // ✅ Plan de Tratamiento
    private String planTratamiento;

    // ✅ Fecha y hora del procedimiento (para calendario)
    private LocalDateTime fechaHoraProcedimiento;

    // ✅ Campos manuales de ingreso / egreso
    private LocalDateTime fechaHoraIngreso;
    private LocalDateTime fechaHoraEgreso;
    private String cuentaActivaUuid;
    private String notaImportante;
    private LocalDateTime notaImportanteFecha;

    // =========================
    // FARMACIA INTERNA
    // =========================
    private List<GmGastoFarmaciaItem> gastosFarmacia = new ArrayList<>();
    private BigDecimal totalGastosFarmacia = BigDecimal.ZERO;

    // =========================
    // HONORARIOS MEDICOS
    // =========================
    private List<GmHonorarioMedicoItem> honorariosMedicos = new ArrayList<>();
    private BigDecimal totalHonorariosMedicos = BigDecimal.ZERO;

    // =========================
    // CARGOS EXTRA PERSISTIDOS
    // =========================
    private List<CargoExtra> cargosExtras = new ArrayList<>();
    private BigDecimal totalInsumos = BigDecimal.ZERO;
    private BigDecimal totalLaboratorios = BigDecimal.ZERO;
    private BigDecimal totalExtras = BigDecimal.ZERO;

    // =========================
    // HABITACION (costo / días)
    // =========================
    private BigDecimal costoHabitacion = BigDecimal.ZERO;
    private Integer diasHabitacion = 0;

    private BigDecimal totalHabitacion = BigDecimal.ZERO;
    private BigDecimal totalIntervencion = BigDecimal.ZERO;

    public GmHabitacion() {
    }

    public GmHabitacion(Long id, String nombre) {
        this.id = id;
        this.nombre = nombre;
        recalcularTotales();
    }

    // =========================
    // LOGICA
    // =========================
    public void recalcularTotales() {
        // Total farmacia
        BigDecimal totalFarm = BigDecimal.ZERO;
        if (gastosFarmacia != null) {
            for (GmGastoFarmaciaItem it : gastosFarmacia) {
                if (it == null) continue;
                BigDecimal pu = nz(it.getPrecioUnitario());
                int qty = safeCantidad(it.getCantidad());
                totalFarm = totalFarm.add(pu.multiply(BigDecimal.valueOf(qty)));
            }
        }
        totalGastosFarmacia = totalFarm;

        // Total honorarios
        BigDecimal totalHon = BigDecimal.ZERO;
        if (honorariosMedicos != null) {
            for (GmHonorarioMedicoItem it : honorariosMedicos) {
                if (it == null) continue;
                totalHon = totalHon.add(nz(it.getMonto()));
            }
        }
        totalHonorariosMedicos = totalHon;

        // Total extras
        BigDecimal sumaInsumos = BigDecimal.ZERO;
        BigDecimal sumaLaboratorios = BigDecimal.ZERO;

        if (cargosExtras == null) {
            cargosExtras = new ArrayList<>();
        }

        for (CargoExtra extra : cargosExtras) {
            if (extra == null) continue;
            extra.recalcularSubtotal();

            BigDecimal subtotal = nz(extra.getSubtotal());
            if (extra.getTipo() == TipoCargoExtra.LABORATORIO) {
                sumaLaboratorios = sumaLaboratorios.add(subtotal);
            } else {
                sumaInsumos = sumaInsumos.add(subtotal);
            }
        }

        this.totalInsumos = sumaInsumos;
        this.totalLaboratorios = sumaLaboratorios;
        this.totalExtras = sumaInsumos.add(sumaLaboratorios);

        // Total habitación
        BigDecimal c = nz(costoHabitacion);
        int d = (diasHabitacion == null || diasHabitacion < 0) ? 0 : diasHabitacion;
        totalHabitacion = c.multiply(BigDecimal.valueOf(d));

        // Total general
        totalIntervencion = totalGastosFarmacia
                .add(totalHonorariosMedicos)
                .add(totalHabitacion)
                .add(totalExtras);
    }

    public void agregarCargoExtra(CargoExtra cargo) {
        if (cargo == null) return;
        if (this.cargosExtras == null) this.cargosExtras = new ArrayList<>();
        cargo.recalcularSubtotal();
        this.cargosExtras.add(cargo);
        recalcularTotales();
    }

    public void agregarCargoExtra(Long id, TipoCargoExtra tipo, String nombre, String descripcion,
                                  Integer cantidad, BigDecimal precioUnitario) {
        agregarCargoExtra(new CargoExtra(id, tipo, nombre, descripcion, cantidad, precioUnitario));
    }

    public void eliminarCargoExtraPorIndice(int index) {
        if (this.cargosExtras == null) return;
        if (index < 0 || index >= this.cargosExtras.size()) return;
        this.cargosExtras.remove(index);
        recalcularTotales();
    }

    public void limpiarCargosExtras() {
        if (this.cargosExtras != null) {
            this.cargosExtras.clear();
        }
        this.totalInsumos = BigDecimal.ZERO;
        this.totalLaboratorios = BigDecimal.ZERO;
        this.totalExtras = BigDecimal.ZERO;
        recalcularTotales();
    }

    public List<CargoExtra> getInsumosAgregados() {
        List<CargoExtra> out = new ArrayList<>();
        if (cargosExtras == null) return out;
        for (CargoExtra extra : cargosExtras) {
            if (extra != null && extra.getTipo() == TipoCargoExtra.INSUMO) {
                out.add(extra);
            }
        }
        return out;
    }

    public List<CargoExtra> getLaboratoriosAgregados() {
        List<CargoExtra> out = new ArrayList<>();
        if (cargosExtras == null) return out;
        for (CargoExtra extra : cargosExtras) {
            if (extra != null && extra.getTipo() == TipoCargoExtra.LABORATORIO) {
                out.add(extra);
            }
        }
        return out;
    }

    // =========================
    // GETTERS / SETTERS
    // =========================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Integer getNumeroHabitacion() { return numeroHabitacion; }
    public void setNumeroHabitacion(Integer numeroHabitacion) {
        this.numeroHabitacion = (numeroHabitacion == null || numeroHabitacion <= 0) ? null : numeroHabitacion;
    }

    public String getAliasHabitacion() { return aliasHabitacion; }
    public void setAliasHabitacion(String aliasHabitacion) { this.aliasHabitacion = clean(aliasHabitacion); }

    public boolean isMostrarBotonEliminarEnLista() {
        return Boolean.TRUE.equals(mostrarBotonEliminarEnLista);
    }

    public void setMostrarBotonEliminarEnLista(Boolean mostrarBotonEliminarEnLista) {
        this.mostrarBotonEliminarEnLista = Boolean.TRUE.equals(mostrarBotonEliminarEnLista);
    }

    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }

    public String getPacienteNombre() { return pacienteNombre; }
    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = clean(pacienteNombre);
        syncPartsFromFullNameIfEmpty();
    }

    public String getPacienteNombres() {
        if (clean(this.pacienteNombres) == null) syncPartsFromFullNameIfEmpty();
        return pacienteNombres;
    }

    public void setPacienteNombres(String pacienteNombres) {
        this.pacienteNombres = clean(pacienteNombres);
        syncFullNameFromParts();
    }

    public String getPacienteApellidos() {
        if (clean(this.pacienteApellidos) == null) syncPartsFromFullNameIfEmpty();
        return pacienteApellidos;
    }

    public void setPacienteApellidos(String pacienteApellidos) {
        this.pacienteApellidos = clean(pacienteApellidos);
        syncFullNameFromParts();
    }

    public Integer getPacienteEdad() { return pacienteEdad; }
    public void setPacienteEdad(Integer pacienteEdad) { this.pacienteEdad = pacienteEdad; }

    public Integer getPacienteEdadMeses() { return pacienteEdadMeses; }
    public void setPacienteEdadMeses(Integer pacienteEdadMeses) { this.pacienteEdadMeses = pacienteEdadMeses; }

    public String getPacienteDpi() { return pacienteDpi; }
    public void setPacienteDpi(String pacienteDpi) { this.pacienteDpi = pacienteDpi; }

    public String getPacienteCorreo() { return pacienteCorreo; }
    public void setPacienteCorreo(String pacienteCorreo) { this.pacienteCorreo = pacienteCorreo; }

    public String getPacienteTelefono() { return pacienteTelefono; }
    public void setPacienteTelefono(String pacienteTelefono) { this.pacienteTelefono = pacienteTelefono; }

    public String getTituloProcedimiento() { return tituloProcedimiento; }
    public void setTituloProcedimiento(String tituloProcedimiento) { this.tituloProcedimiento = tituloProcedimiento; }

    public String getDoctorAsignado() { return doctorAsignado; }
    public void setDoctorAsignado(String doctorAsignado) { this.doctorAsignado = doctorAsignado; }

    public String getPlanTratamiento() { return planTratamiento; }
    public void setPlanTratamiento(String planTratamiento) { this.planTratamiento = planTratamiento; }

    public LocalDateTime getFechaHoraProcedimiento() { return fechaHoraProcedimiento; }
    public void setFechaHoraProcedimiento(LocalDateTime fechaHoraProcedimiento) {
        this.fechaHoraProcedimiento = fechaHoraProcedimiento;
    }

    public LocalDateTime getFechaHoraIngreso() { return fechaHoraIngreso; }
    public void setFechaHoraIngreso(LocalDateTime fechaHoraIngreso) {
        this.fechaHoraIngreso = fechaHoraIngreso;
    }

    public LocalDateTime getFechaHoraEgreso() { return fechaHoraEgreso; }
    public void setFechaHoraEgreso(LocalDateTime fechaHoraEgreso) {
        this.fechaHoraEgreso = fechaHoraEgreso;
    }

    public String getCuentaActivaUuid() { return cuentaActivaUuid; }
    public void setCuentaActivaUuid(String cuentaActivaUuid) { this.cuentaActivaUuid = cuentaActivaUuid; }

    public String getNotaImportante() { return notaImportante; }
    public void setNotaImportante(String notaImportante) { this.notaImportante = clean(notaImportante); }

    public LocalDateTime getNotaImportanteFecha() { return notaImportanteFecha; }
    public void setNotaImportanteFecha(LocalDateTime notaImportanteFecha) { this.notaImportanteFecha = notaImportanteFecha; }

    public List<GmGastoFarmaciaItem> getGastosFarmacia() { return gastosFarmacia; }
    public void setGastosFarmacia(List<GmGastoFarmaciaItem> gastosFarmacia) {
        this.gastosFarmacia = (gastosFarmacia == null) ? new ArrayList<>() : gastosFarmacia;
        recalcularTotales();
    }

    public BigDecimal getTotalGastosFarmacia() { return totalGastosFarmacia; }
    public void setTotalGastosFarmacia(BigDecimal totalGastosFarmacia) {
        this.totalGastosFarmacia = nz(totalGastosFarmacia);
    }

    public List<GmHonorarioMedicoItem> getHonorariosMedicos() { return honorariosMedicos; }
    public void setHonorariosMedicos(List<GmHonorarioMedicoItem> honorariosMedicos) {
        this.honorariosMedicos = (honorariosMedicos == null) ? new ArrayList<>() : honorariosMedicos;
        recalcularTotales();
    }

    public BigDecimal getTotalHonorariosMedicos() { return totalHonorariosMedicos; }
    public void setTotalHonorariosMedicos(BigDecimal totalHonorariosMedicos) {
        this.totalHonorariosMedicos = nz(totalHonorariosMedicos);
    }

    public List<CargoExtra> getCargosExtras() { return cargosExtras; }
    public void setCargosExtras(List<CargoExtra> cargosExtras) {
        this.cargosExtras = (cargosExtras == null) ? new ArrayList<>() : cargosExtras;
        recalcularTotales();
    }

    public BigDecimal getTotalInsumos() { return totalInsumos; }
    public void setTotalInsumos(BigDecimal totalInsumos) {
        this.totalInsumos = nz(totalInsumos);
    }

    public BigDecimal getTotalLaboratorios() { return totalLaboratorios; }
    public void setTotalLaboratorios(BigDecimal totalLaboratorios) {
        this.totalLaboratorios = nz(totalLaboratorios);
    }

    public BigDecimal getTotalExtras() { return totalExtras; }
    public void setTotalExtras(BigDecimal totalExtras) {
        this.totalExtras = nz(totalExtras);
    }

    public BigDecimal getCostoHabitacion() { return costoHabitacion; }
    public void setCostoHabitacion(BigDecimal costoHabitacion) {
        this.costoHabitacion = nz(costoHabitacion);
        recalcularTotales();
    }

    public Integer getDiasHabitacion() { return diasHabitacion; }
    public void setDiasHabitacion(Integer diasHabitacion) {
        this.diasHabitacion = (diasHabitacion == null || diasHabitacion < 0) ? 0 : diasHabitacion;
        recalcularTotales();
    }

    public BigDecimal getTotalHabitacion() { return totalHabitacion; }
    public void setTotalHabitacion(BigDecimal totalHabitacion) { this.totalHabitacion = nz(totalHabitacion); }

    public BigDecimal getTotalIntervencion() { return totalIntervencion; }
    public void setTotalIntervencion(BigDecimal totalIntervencion) {
        this.totalIntervencion = nz(totalIntervencion);
    }

    public void limpiarParaNuevoPaciente() {
        this.pacienteNombre = null;
        this.pacienteNombres = null;
        this.pacienteApellidos = null;
        this.pacienteEdad = null;
        this.pacienteEdadMeses = null;
        this.pacienteDpi = null;
        this.pacienteTelefono = null;
        this.pacienteCorreo = null;
        this.tituloProcedimiento = null;
        this.doctorAsignado = null;
        this.planTratamiento = null;
        this.fechaHoraProcedimiento = null;

        this.fechaHoraIngreso = null;
        this.fechaHoraEgreso = null;
        this.cuentaActivaUuid = null;
        this.notaImportante = null;
        this.notaImportanteFecha = null;
    }

    /**
     * Limpia toda la cuenta para reutilizar la habitación inmediatamente.
     * No devuelve stock; solo deja la habitación en blanco.
     */
    public void limpiarCuentaCompleta() {
        limpiarParaNuevoPaciente();

        if (this.gastosFarmacia != null) this.gastosFarmacia.clear();
        if (this.honorariosMedicos != null) this.honorariosMedicos.clear();
        if (this.cargosExtras != null) this.cargosExtras.clear();

        this.costoHabitacion = BigDecimal.ZERO;
        this.diasHabitacion = 0;

        this.totalGastosFarmacia = BigDecimal.ZERO;
        this.totalHonorariosMedicos = BigDecimal.ZERO;
        this.totalInsumos = BigDecimal.ZERO;
        this.totalLaboratorios = BigDecimal.ZERO;
        this.totalExtras = BigDecimal.ZERO;
        this.totalHabitacion = BigDecimal.ZERO;
        this.totalIntervencion = BigDecimal.ZERO;

        this.estado = Estado.DISPONIBLE;
    }

    // =========================================================
    // COMPATIBILIDAD CON VISTAS
    // =========================================================
    public BigDecimal getTotalCuenta() {
        return totalIntervencion == null ? BigDecimal.ZERO : totalIntervencion;
    }

    public void setTotalCuenta(BigDecimal v) {
        this.totalIntervencion = nz(v);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static int safeCantidad(Integer value) {
        return (value == null || value < 0) ? 0 : value;
    }

    private static NameParts splitNombreApellido(String full) {
        String t = clean(full);
        if (t == null) return new NameParts(null, null);

        String[] parts = t.split(" ");
        if (parts.length <= 1) return new NameParts(t, null);

        String apellido = parts[parts.length - 1];
        StringBuilder nombres = new StringBuilder();
        for (int i = 0; i < parts.length - 1; i++) {
            if (i > 0) nombres.append(" ");
            nombres.append(parts[i]);
        }

        return new NameParts(clean(nombres.toString()), clean(apellido));
    }

    private static String joinNombre(String nombres, String apellidos) {
        String n = clean(nombres);
        String a = clean(apellidos);
        if (n == null && a == null) return null;
        if (n == null) return a;
        if (a == null) return n;
        return (n + " " + a).trim();
    }

    private static class NameParts {
        final String nombres;
        final String apellidos;

        NameParts(String nombres, String apellidos) {
            this.nombres = nombres;
            this.apellidos = apellidos;
        }
    }

    private void syncFullNameFromParts() {
        this.pacienteNombre = joinNombre(this.pacienteNombres, this.pacienteApellidos);
    }

    private void syncPartsFromFullNameIfEmpty() {
        if (clean(this.pacienteNombres) != null || clean(this.pacienteApellidos) != null) return;

        NameParts p = splitNombreApellido(this.pacienteNombre);
        this.pacienteNombres = p.nombres;
        this.pacienteApellidos = p.apellidos;
    }

    private static String clean(String value) {
        if (value == null) return null;
        String v = value.trim().replaceAll("\\s+", " ");
        return v.isBlank() ? null : v;
    }
}
