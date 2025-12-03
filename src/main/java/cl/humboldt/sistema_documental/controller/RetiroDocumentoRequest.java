package cl.humboldt.sistema_documental.controller;

/**
 * DTO simple para recibir los datos del retiro de documento
 * desde el frontend (nombrePersona y motivo).
 */
public class RetiroDocumentoRequest {

    private String nombrePersona;
    private String motivo;

    public RetiroDocumentoRequest() {
    }

    public String getNombrePersona() {
        return nombrePersona;
    }

    public void setNombrePersona(String nombrePersona) {
        this.nombrePersona = nombrePersona;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}