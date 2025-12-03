package cl.humboldt.sistema_documental.dto;

import java.time.LocalDateTime;

public class DatosRetiroDTO {

    // Opcional: si en algún flujo envías también el id del documento
    private Long documentoId;

    private String nombrePersona;
    private String motivo;

    // Nuevo: teléfono de WhatsApp opcional
    private String telefonoWhatsapp;

    // Nuevos campos para soportar el flujo de voucher
    private String codigoVoucher;      // puede venir desde el frontend o quedar en null
    private LocalDateTime fechaRetiro; // puede venir desde el frontend o quedar en null

    public Long getDocumentoId() {
        return documentoId;
    }

    public void setDocumentoId(Long documentoId) {
        this.documentoId = documentoId;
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

    public String getTelefonoWhatsapp() {
        return telefonoWhatsapp;
    }

    public void setTelefonoWhatsapp(String telefonoWhatsapp) {
        this.telefonoWhatsapp = telefonoWhatsapp;
    }

    public String getCodigoVoucher() {
        return codigoVoucher;
    }

    public void setCodigoVoucher(String codigoVoucher) {
        this.codigoVoucher = codigoVoucher;
    }

    public LocalDateTime getFechaRetiro() {
        return fechaRetiro;
    }

    public void setFechaRetiro(LocalDateTime fechaRetiro) {
        this.fechaRetiro = fechaRetiro;
    }
}