package com.medident.medident.dto;

public class AuditoriaCambioItem {

    private String nombreCampo;
    private String etiquetaVisible;
    private String valorAnterior;
    private String valorNuevo;
    private String tipoCambio;

    public AuditoriaCambioItem() {
    }

    public AuditoriaCambioItem(String nombreCampo,
                               String etiquetaVisible,
                               String valorAnterior,
                               String valorNuevo,
                               String tipoCambio) {
        this.nombreCampo = nombreCampo;
        this.etiquetaVisible = etiquetaVisible;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
        this.tipoCambio = tipoCambio;
    }

    public String getNombreCampo() {
        return nombreCampo;
    }

    public void setNombreCampo(String nombreCampo) {
        this.nombreCampo = nombreCampo;
    }

    public String getEtiquetaVisible() {
        return etiquetaVisible;
    }

    public void setEtiquetaVisible(String etiquetaVisible) {
        this.etiquetaVisible = etiquetaVisible;
    }

    public String getValorAnterior() {
        return valorAnterior;
    }

    public void setValorAnterior(String valorAnterior) {
        this.valorAnterior = valorAnterior;
    }

    public String getValorNuevo() {
        return valorNuevo;
    }

    public void setValorNuevo(String valorNuevo) {
        this.valorNuevo = valorNuevo;
    }

    public String getTipoCambio() {
        return tipoCambio;
    }

    public void setTipoCambio(String tipoCambio) {
        this.tipoCambio = tipoCambio;
    }
}
