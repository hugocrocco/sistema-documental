package cl.humboldt.sistema_documental.controller;

import java.util.List;

public class VoucherMultipleRequest {

    // el front envía ambos por compatibilidad; usamos el que venga con datos
    private List<Long> idsDocumento;
    private List<Long> documentos;
    private String nombrePersona;
    private String motivo;

    // Devuelve la lista efectiva de IDs (idsDocumento o documentos)
    public List<Long> getIdsEfectivos() {
        if (idsDocumento != null && !idsDocumento.isEmpty()) {
            return idsDocumento;
        }
        return documentos;
    }

    public List<Long> getIdsDocumento() {
        return idsDocumento;
    }

    public void setIdsDocumento(List<Long> idsDocumento) {
        this.idsDocumento = idsDocumento;
    }

    public List<Long> getDocumentos() {
        return documentos;
    }

    public void setDocumentos(List<Long> documentos) {
        this.documentos = documentos;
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