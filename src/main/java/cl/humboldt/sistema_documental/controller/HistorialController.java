package cl.humboldt.sistema_documental.controller;

import cl.humboldt.sistema_documental.model.DescargaDocumento;
import cl.humboldt.sistema_documental.model.Documento;
import cl.humboldt.sistema_documental.model.RetiroDocumento;
import cl.humboldt.sistema_documental.repository.DescargaDocumentoRepository;
import cl.humboldt.sistema_documental.repository.DocumentoRepository;
import cl.humboldt.sistema_documental.repository.RetiroDocumentoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/historial")
@CrossOrigin(origins = "*")
public class HistorialController {

    private final DocumentoRepository documentoRepository;
    private final RetiroDocumentoRepository retiroDocumentoRepository;
    private final DescargaDocumentoRepository descargaDocumentoRepository;

    public HistorialController(DocumentoRepository documentoRepository,
                               RetiroDocumentoRepository retiroDocumentoRepository,
                               DescargaDocumentoRepository descargaDocumentoRepository) {
        this.documentoRepository = documentoRepository;
        this.retiroDocumentoRepository = retiroDocumentoRepository;
        this.descargaDocumentoRepository = descargaDocumentoRepository;
    }

    // GET /api/historial/documentos/{id}
    @GetMapping("/documentos/{id}")
    public HistorialDocumentoResponse historialPorDocumento(@PathVariable Long id) {

        Documento documento = documentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Documento no encontrado"));

        // Retiros asociados
        List<RetiroDocumento> retiros = retiroDocumentoRepository.findByDocumento(documento);

        // Descargas digitales asociadas
        List<DescargaDocumento> descargas = descargaDocumentoRepository.findByDocumento(documento);

        // Armamos el DTO de respuesta
        HistorialDocumentoResponse resp = new HistorialDocumentoResponse();
        resp.setIdDocumento(documento.getId());
        resp.setCodigo(documento.getCodigo());
        resp.setNombre(documento.getNombre());
        resp.setBarco(documento.getBarco());
        resp.setUbicacion(documento.getUbicacion());
        resp.setEstadoDocumento(documento.getEstadoDocumento());
        resp.setTieneDigital(documento.getRutaDigital() != null && !documento.getRutaDigital().isBlank());

        // Mapear retiros -> RetiroResumen
        List<RetiroResumen> listaRetiros = retiros.stream().map(r -> {
            RetiroResumen rr = new RetiroResumen();
            rr.setId(r.getId());
            rr.setCodigoVoucher(r.getCodigoVoucher());
            rr.setNombrePersona(r.getNombrePersona());
            rr.setEstado(r.getEstado());
            rr.setFechaRetiro(r.getFechaRetiro());
            rr.setFechaDevolucion(r.getFechaDevolucion());
            return rr;
        }).collect(Collectors.toList());
        resp.setRetiros(listaRetiros);

        // Mapear descargas -> DescargaResumen
        List<DescargaResumen> listaDescargas = descargas.stream().map(d -> {
            DescargaResumen dr = new DescargaResumen();
            dr.setId(d.getId());
            dr.setNombrePersona(d.getNombrePersona());
            dr.setFechaDescarga(d.getFechaDescarga());
            return dr;
        }).collect(Collectors.toList());
        resp.setDescargas(listaDescargas);

        return resp;
    }

    // ===== DTOs internos para el historial =====
    public static class HistorialDocumentoResponse {
        private Long idDocumento;
        private String codigo;
        private String nombre;
        private String barco;
        private String ubicacion;
        private String estadoDocumento;
        private boolean tieneDigital;
        private List<RetiroResumen> retiros;
        private List<DescargaResumen> descargas;

        public Long getIdDocumento() {
            return idDocumento;
        }

        public void setIdDocumento(Long idDocumento) {
            this.idDocumento = idDocumento;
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

        public String getBarco() {
            return barco;
        }

        public void setBarco(String barco) {
            this.barco = barco;
        }

        public String getUbicacion() {
            return ubicacion;
        }

        public void setUbicacion(String ubicacion) {
            this.ubicacion = ubicacion;
        }

        public String getEstadoDocumento() {
            return estadoDocumento;
        }

        public void setEstadoDocumento(String estadoDocumento) {
            this.estadoDocumento = estadoDocumento;
        }

        public boolean isTieneDigital() {
            return tieneDigital;
        }

        public void setTieneDigital(boolean tieneDigital) {
            this.tieneDigital = tieneDigital;
        }

        public List<RetiroResumen> getRetiros() {
            return retiros;
        }

        public void setRetiros(List<RetiroResumen> retiros) {
            this.retiros = retiros;
        }

        public List<DescargaResumen> getDescargas() {
            return descargas;
        }

        public void setDescargas(List<DescargaResumen> descargas) {
            this.descargas = descargas;
        }
    }

    public static class RetiroResumen {
        private Long id;
        private String codigoVoucher;
        private String nombrePersona;
        private String estado;
        private LocalDateTime fechaRetiro;
        private LocalDateTime fechaDevolucion;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getCodigoVoucher() {
            return codigoVoucher;
        }

        public void setCodigoVoucher(String codigoVoucher) {
            this.codigoVoucher = codigoVoucher;
        }

        public String getNombrePersona() {
            return nombrePersona;
        }

        public void setNombrePersona(String nombrePersona) {
            this.nombrePersona = nombrePersona;
        }

        public String getEstado() {
            return estado;
        }

        public void setEstado(String estado) {
            this.estado = estado;
        }

        public LocalDateTime getFechaRetiro() {
            return fechaRetiro;
        }

        public void setFechaRetiro(LocalDateTime fechaRetiro) {
            this.fechaRetiro = fechaRetiro;
        }

        public LocalDateTime getFechaDevolucion() {
            return fechaDevolucion;
        }

        public void setFechaDevolucion(LocalDateTime fechaDevolucion) {
            this.fechaDevolucion = fechaDevolucion;
        }
    }

    public static class DescargaResumen {
        private Long id;
        private String nombrePersona;
        private LocalDateTime fechaDescarga;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getNombrePersona() {
            return nombrePersona;
        }

        public void setNombrePersona(String nombrePersona) {
            this.nombrePersona = nombrePersona;
        }

        public LocalDateTime getFechaDescarga() {
            return fechaDescarga;
        }

        public void setFechaDescarga(LocalDateTime fechaDescarga) {
            this.fechaDescarga = fechaDescarga;
        }
    }
}