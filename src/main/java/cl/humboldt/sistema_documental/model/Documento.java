package cl.humboldt.sistema_documental.model;

import jakarta.persistence.*;

@Entity
@Table(name = "documento")
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Código del documento (número / referencia del manual o plano)
    @Column(length = 255)
    private String codigo;

    // Nombre amigable del documento (usamos normalmente la descripción del Excel)
    @Column(length = 255)
    private String nombre;

    // Descripción tal como viene del Excel
    @Column(length = 255)
    private String descripcion;

    // Tipo de documento: Manual, Plano, Certificado, etc.
    @Column(length = 255)
    private String tipo;

    // Ubicación física construida: "B98 - Nivel 1 - Caja X - N° Y"
    @Column(length = 255)
    private String ubicacion;

    // Nombre del barco (BASTOS 1)
    @Column(length = 255)
    private String barco;

    // Astillero de construcción
    @Column(length = 255)
    private String astillero;

    // Yard Number (número de construcción en el astillero)
    @Column(name = "yardno", length = 255)
    private String yardNo;

    // Estado del documento: DISPONIBLE, RETIRADO, etc.
    @Column(name = "estado_documento", length = 255)
    private String estadoDocumento;

    // Indica si tiene versión digital en el sistema
    @Column(name = "tiene_digital")
    private Boolean tieneDigital;

    // Ruta o nombre de archivo en el servidor para la versión digital
    @Column(name = "ruta_digital", length = 255)
    private String rutaDigital;

    // ================== GETTERS y SETTERS ==================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public String getBarco() {
        return barco;
    }

    public void setBarco(String barco) {
        this.barco = barco;
    }

    public String getAstillero() {
        return astillero;
    }

    public void setAstillero(String astillero) {
        this.astillero = astillero;
    }

    public String getYardNo() {
        return yardNo;
    }

    public void setYardNo(String yardNo) {
        this.yardNo = yardNo;
    }

    public String getEstadoDocumento() {
        return estadoDocumento;
    }

    public void setEstadoDocumento(String estadoDocumento) {
        this.estadoDocumento = estadoDocumento;
    }

    public Boolean getTieneDigital() {
        return tieneDigital;
    }

    public void setTieneDigital(Boolean tieneDigital) {
        this.tieneDigital = tieneDigital;
    }

    public String getRutaDigital() {
        return rutaDigital;
    }

    public void setRutaDigital(String rutaDigital) {
        this.rutaDigital = rutaDigital;
    }
}