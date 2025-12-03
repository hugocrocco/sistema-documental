package cl.humboldt.sistema_documental.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "subidas_documento")
public class SubidaDocumento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "documento_id", nullable = false)
    private Documento documento;

    @Column(name = "nombre_persona", nullable = false)
    private String nombrePersona;

    @Column(name = "archivo_original", nullable = false)
    private String archivoOriginal;

    @Column(name = "archivo_servidor", nullable = false)
    private String archivoServidor;

    @Column(name = "fecha_subida", nullable = false)
    private LocalDateTime fechaSubida;

    // Getters y setters

    public Long getId() {
        return id;
    }

    public Documento getDocumento() {
        return documento;
    }

    public void setDocumento(Documento documento) {
        this.documento = documento;
    }

    public String getNombrePersona() {
        return nombrePersona;
    }

    public void setNombrePersona(String nombrePersona) {
        this.nombrePersona = nombrePersona;
    }

    public String getArchivoOriginal() {
        return archivoOriginal;
    }

    public void setArchivoOriginal(String archivoOriginal) {
        this.archivoOriginal = archivoOriginal;
    }

    public String getArchivoServidor() {
        return archivoServidor;
    }

    public void setArchivoServidor(String archivoServidor) {
        this.archivoServidor = archivoServidor;
    }

    public LocalDateTime getFechaSubida() {
        return fechaSubida;
    }

    public void setFechaSubida(LocalDateTime fechaSubida) {
        this.fechaSubida = fechaSubida;
    }
}