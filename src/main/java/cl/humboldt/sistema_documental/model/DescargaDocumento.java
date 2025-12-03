// src/main/java/cl/humboldt/sistema_documental/model/DescargaDocumento.java
package cl.humboldt.sistema_documental.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "descargas_documento")
public class DescargaDocumento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "documento_id", nullable = false)
    private Documento documento;

    @Column(name = "nombre_persona", nullable = false)
    private String nombrePersona;

    @Column(name = "fecha_descarga", nullable = false)
    private LocalDateTime fechaDescarga;

    // getters y setters

    public Long getId() { return id; }

    public Documento getDocumento() { return documento; }
    public void setDocumento(Documento documento) { this.documento = documento; }

    public String getNombrePersona() { return nombrePersona; }
    public void setNombrePersona(String nombrePersona) { this.nombrePersona = nombrePersona; }

    public LocalDateTime getFechaDescarga() { return fechaDescarga; }
    public void setFechaDescarga(LocalDateTime fechaDescarga) { this.fechaDescarga = fechaDescarga; }
}