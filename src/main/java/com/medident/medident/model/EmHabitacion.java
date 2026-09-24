package com.medident.medident.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EmHabitacion {

    public enum Estado {
        DISPONIBLE,
        OCUPADA,
        FINALIZADA,
        CREDITO_POR_CERRAR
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
    private Integer orden;
    private Boolean mostrarBotonEliminarEnLista = Boolean.FALSE;
    private Estado estado;

    /**
     * Compatibilidad: aquí puede venir el nombre completo.
     */
    private String pacienteNombre;

    private String pacienteNombres;
    private String pacienteApellidos;

    private Integer pacienteEdad;
    private Integer pacienteEdadMeses;
    private String pacienteDpi;
    private String pacienteTelefono;
    private String pacienteCorreo;

    private String diagnostico;
    private String doctorAsignado;
    private String planTratamiento;
    private String notaImportante;
    private LocalDateTime notaImportanteFecha;

    private LocalDateTime fechaHoraIngreso;
    private LocalDateTime fechaHoraEgreso;

    private List<EmGastoFarmaciaItem> gastosFarmacia = new ArrayList<>();
    private List<EmHonorarioMedicoItem> honorariosMedicos = new ArrayList<>();

    // Nuevos extras persistidos
    private List<CargoExtra> cargosExtras = new ArrayList<>();

    private BigDecimal totalGastosFarmacia = BigDecimal.ZERO;
    private BigDecimal totalHonorariosMedicos = BigDecimal.ZERO;
    private BigDecimal totalInsumos = BigDecimal.ZERO;
    private BigDecimal totalLaboratorios = BigDecimal.ZERO;
    private BigDecimal totalExtras = BigDecimal.ZERO;
    private BigDecimal totalCuenta = BigDecimal.ZERO;

    public void recalcularTotales() {
        BigDecimal farm = BigDecimal.ZERO;
        if (gastosFarmacia != null) {
            for (EmGastoFarmaciaItem it : gastosFarmacia) {
                if (it == null) continue;
                BigDecimal pu = nz(it.getPrecioUnitario());
                int qty = safeCantidad(it.getCantidad());
                if (qty <= 0) continue;
                farm = farm.add(pu.multiply(BigDecimal.valueOf(qty)));
            }
        }

        BigDecimal hon = BigDecimal.ZERO;
        if (honorariosMedicos != null) {
            for (EmHonorarioMedicoItem it : honorariosMedicos) {
                if (it == null) continue;
                BigDecimal m = nz(it.getMonto());
                if (m.compareTo(BigDecimal.ZERO) <= 0) continue;
                hon = hon.add(m);
            }
        }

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

        this.totalGastosFarmacia = farm;
        this.totalHonorariosMedicos = hon;
        this.totalInsumos = sumaInsumos;
        this.totalLaboratorios = sumaLaboratorios;
        this.totalExtras = sumaInsumos.add(sumaLaboratorios);
        this.totalCuenta = farm.add(hon).add(this.totalExtras);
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

    public void limpiarCuentaCompleta() {
        this.estado = Estado.DISPONIBLE;

        this.pacienteNombre = null;
        this.pacienteNombres = null;
        this.pacienteApellidos = null;

        this.pacienteEdad = null;
        this.pacienteEdadMeses = null;
        this.pacienteDpi = null;
        this.pacienteTelefono = null;
        this.pacienteCorreo = null;

        this.diagnostico = null;
        this.doctorAsignado = null;
        this.planTratamiento = null;
        this.notaImportante = null;
        this.notaImportanteFecha = null;

        this.fechaHoraIngreso = null;
        this.fechaHoraEgreso = null;

        if (this.gastosFarmacia != null) this.gastosFarmacia.clear();
        if (this.honorariosMedicos != null) this.honorariosMedicos.clear();
        if (this.cargosExtras != null) this.cargosExtras.clear();

        this.totalGastosFarmacia = BigDecimal.ZERO;
        this.totalHonorariosMedicos = BigDecimal.ZERO;
        this.totalInsumos = BigDecimal.ZERO;
        this.totalLaboratorios = BigDecimal.ZERO;
        this.totalExtras = BigDecimal.ZERO;
        this.totalCuenta = BigDecimal.ZERO;
    }

    // =========================
    // Helpers de nombre
    // =========================
    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim().replaceAll("\\s+", " ");
        return t.isBlank() ? null : t;
    }

    private static NameParts splitNombreApellido(String full) {
        String t = trimOrNull(full);
        if (t == null) return new NameParts(null, null);

        String[] parts = t.split(" ");
        if (parts.length <= 1) return new NameParts(t, null);

        String apellido = parts[parts.length - 1];
        StringBuilder nombres = new StringBuilder();
        for (int i = 0; i < parts.length - 1; i++) {
            if (i > 0) nombres.append(" ");
            nombres.append(parts[i]);
        }

        return new NameParts(trimOrNull(nombres.toString()), trimOrNull(apellido));
    }

    private static String joinNombre(String nombres, String apellidos) {
        String n = trimOrNull(nombres);
        String a = trimOrNull(apellidos);
        if (n == null && a == null) return null;
        if (n == null) return a;
        if (a == null) return n;
        return (n + " " + a).trim();
    }

    private static class NameParts {
        final String nombres;
        final String apellidos;
        NameParts(String n, String a) {
            this.nombres = n;
            this.apellidos = a;
        }
    }

    private void syncFullNameFromParts() {
        String full = joinNombre(this.pacienteNombres, this.pacienteApellidos);
        this.pacienteNombre = full;
    }

    private void syncPartsFromFullNameIfEmpty() {
        if (trimOrNull(this.pacienteNombres) != null || trimOrNull(this.pacienteApellidos) != null) return;

        NameParts p = splitNombreApellido(this.pacienteNombre);
        this.pacienteNombres = p.nombres;
        this.pacienteApellidos = p.apellidos;
    }

    // =========================
    // Getters/Setters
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
    public void setAliasHabitacion(String aliasHabitacion) { this.aliasHabitacion = trimOrNull(aliasHabitacion); }

    public boolean isMostrarBotonEliminarEnLista() {
        return Boolean.TRUE.equals(mostrarBotonEliminarEnLista);
    }

    public void setMostrarBotonEliminarEnLista(Boolean mostrarBotonEliminarEnLista) {
        this.mostrarBotonEliminarEnLista = Boolean.TRUE.equals(mostrarBotonEliminarEnLista);
    }

    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) {
        this.orden = (orden == null || orden < 0) ? null : orden;
    }

    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }

    public String getPacienteNombre() { return pacienteNombre; }
    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = trimOrNull(pacienteNombre);
        syncPartsFromFullNameIfEmpty();
    }

    public String getPacienteNombres() {
        if (trimOrNull(this.pacienteNombres) == null) syncPartsFromFullNameIfEmpty();
        return pacienteNombres;
    }

    public void setPacienteNombres(String pacienteNombres) {
        this.pacienteNombres = trimOrNull(pacienteNombres);
        syncFullNameFromParts();
    }

    public String getPacienteApellidos() {
        if (trimOrNull(this.pacienteApellidos) == null) syncPartsFromFullNameIfEmpty();
        return pacienteApellidos;
    }

    public void setPacienteApellidos(String pacienteApellidos) {
        this.pacienteApellidos = trimOrNull(pacienteApellidos);
        syncFullNameFromParts();
    }

    public Integer getPacienteEdad() { return pacienteEdad; }
    public void setPacienteEdad(Integer pacienteEdad) { this.pacienteEdad = pacienteEdad; }

    public Integer getPacienteEdadMeses() { return pacienteEdadMeses; }
    public void setPacienteEdadMeses(Integer pacienteEdadMeses) { this.pacienteEdadMeses = pacienteEdadMeses; }

    public String getPacienteDpi() { return pacienteDpi; }
    public void setPacienteDpi(String pacienteDpi) { this.pacienteDpi = trimOrNull(pacienteDpi); }

    public String getPacienteTelefono() { return pacienteTelefono; }
    public void setPacienteTelefono(String pacienteTelefono) { this.pacienteTelefono = trimOrNull(pacienteTelefono); }

    public String getPacienteCorreo() { return pacienteCorreo; }
    public void setPacienteCorreo(String pacienteCorreo) { this.pacienteCorreo = trimOrNull(pacienteCorreo); }

    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = trimOrNull(diagnostico); }

    public String getDoctorAsignado() { return doctorAsignado; }
    public void setDoctorAsignado(String doctorAsignado) { this.doctorAsignado = trimOrNull(doctorAsignado); }

    public String getPlanTratamiento() { return planTratamiento; }
    public void setPlanTratamiento(String planTratamiento) { this.planTratamiento = trimOrNull(planTratamiento); }

    public String getNotaImportante() { return notaImportante; }
    public void setNotaImportante(String notaImportante) { this.notaImportante = trimOrNull(notaImportante); }

    public LocalDateTime getNotaImportanteFecha() { return notaImportanteFecha; }
    public void setNotaImportanteFecha(LocalDateTime notaImportanteFecha) { this.notaImportanteFecha = notaImportanteFecha; }

    public LocalDateTime getFechaHoraIngreso() {
        return fechaHoraIngreso;
    }

    public void setFechaHoraIngreso(LocalDateTime fechaHoraIngreso) {
        this.fechaHoraIngreso = fechaHoraIngreso;
    }

    public LocalDateTime getFechaHoraEgreso() {
        return fechaHoraEgreso;
    }

    public void setFechaHoraEgreso(LocalDateTime fechaHoraEgreso) {
        this.fechaHoraEgreso = fechaHoraEgreso;
    }

    public List<EmGastoFarmaciaItem> getGastosFarmacia() { return gastosFarmacia; }
    public void setGastosFarmacia(List<EmGastoFarmaciaItem> gastosFarmacia) {
        this.gastosFarmacia = (gastosFarmacia == null) ? new ArrayList<>() : gastosFarmacia;
        recalcularTotales();
    }

    public List<EmHonorarioMedicoItem> getHonorariosMedicos() { return honorariosMedicos; }
    public void setHonorariosMedicos(List<EmHonorarioMedicoItem> honorariosMedicos) {
        this.honorariosMedicos = (honorariosMedicos == null) ? new ArrayList<>() : honorariosMedicos;
        recalcularTotales();
    }

    public List<CargoExtra> getCargosExtras() { return cargosExtras; }
    public void setCargosExtras(List<CargoExtra> cargosExtras) {
        this.cargosExtras = (cargosExtras == null) ? new ArrayList<>() : cargosExtras;
        recalcularTotales();
    }

    public BigDecimal getTotalGastosFarmacia() { return totalGastosFarmacia; }
    public void setTotalGastosFarmacia(BigDecimal totalGastosFarmacia) {
        this.totalGastosFarmacia = nz(totalGastosFarmacia);
    }

    public BigDecimal getTotalHonorariosMedicos() { return totalHonorariosMedicos; }
    public void setTotalHonorariosMedicos(BigDecimal totalHonorariosMedicos) {
        this.totalHonorariosMedicos = nz(totalHonorariosMedicos);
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

    public BigDecimal getTotalCuenta() { return totalCuenta; }
    public void setTotalCuenta(BigDecimal totalCuenta) {
        this.totalCuenta = nz(totalCuenta);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static int safeCantidad(Integer value) {
        return (value == null || value < 0) ? 0 : value;
    }

    private static String clean(String value) {
        if (value == null) return null;
        String v = value.trim().replaceAll("\\s+", " ");
        return v.isBlank() ? null : v;
    }
}
