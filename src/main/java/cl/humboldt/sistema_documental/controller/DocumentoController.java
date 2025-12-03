package cl.humboldt.sistema_documental.controller;

import cl.humboldt.sistema_documental.model.*;
import cl.humboldt.sistema_documental.repository.*;
import cl.humboldt.sistema_documental.service.PdfVoucherService;
import cl.humboldt.sistema_documental.service.InventarioImportService;
import com.itextpdf.text.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/documentos")
@CrossOrigin(origins = "*")
public class DocumentoController {

    private final DocumentoRepository documentoRepository;
    private final RetiroDocumentoRepository retiroDocumentoRepository;
    private final PdfVoucherService pdfVoucherService;
    private final DescargaDocumentoRepository descargaDocumentoRepository;
    private final SubidaDocumentoRepository subidaDocumentoRepository;
    private final InventarioImportService inventarioImportService;

    @Autowired
    public DocumentoController(DocumentoRepository documentoRepository,
                               RetiroDocumentoRepository retiroDocumentoRepository,
                               PdfVoucherService pdfVoucherService,
                               DescargaDocumentoRepository descargaDocumentoRepository,
                               SubidaDocumentoRepository subidaDocumentoRepository,
                               InventarioImportService inventarioImportService) {
        this.documentoRepository = documentoRepository;
        this.retiroDocumentoRepository = retiroDocumentoRepository;
        this.pdfVoucherService = pdfVoucherService;
        this.descargaDocumentoRepository = descargaDocumentoRepository;
        this.subidaDocumentoRepository = subidaDocumentoRepository;
        this.inventarioImportService = inventarioImportService;
    }

    // ========= 1) LISTAR TODOS LOS DOCUMENTOS ==========
    @GetMapping
    public List<Documento> listarDocumentos() {
        return documentoRepository.findAll();
    }

    // ========= 2) BUSCAR DOCUMENTOS POR TEXTO ==========
    @GetMapping("/buscar")
    public List<Documento> buscarDocumentos(@RequestParam("texto") String texto) {
        String t = texto.toLowerCase();

        return documentoRepository.findAll()
                .stream()
                .filter(d ->
                        (d.getNombre() != null && d.getNombre().toLowerCase().contains(t)) ||
                        (d.getCodigo() != null && d.getCodigo().toLowerCase().contains(t)) ||
                        (d.getBarco() != null && d.getBarco().toLowerCase().contains(t)) ||
                        (d.getTipo() != null && d.getTipo().toLowerCase().contains(t)) ||
                        (d.getDescripcion() != null && d.getDescripcion().toLowerCase().contains(t))
                )
                .collect(Collectors.toList());
    }

    // ========= 3) GENERAR VOUCHER + REGISTRAR RETIRO ==========
    @PostMapping("/{id}/voucher")
    public ResponseEntity<byte[]> generarVoucher(
            @PathVariable Long id,
            @RequestBody RetiroDocumentoRequest request
    ) throws DocumentException {

        Documento documento = documentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Documento no encontrado"));

        String codigoVoucher = "VCH-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDateTime fechaRetiro = LocalDateTime.now();

        // Crear y guardar el retiro
        RetiroDocumento retiro = new RetiroDocumento();
        retiro.setDocumento(documento);
        retiro.setNombrePersona(request.getNombrePersona());
        retiro.setObservaciones(request.getMotivo()); // usamos observaciones como motivo
        retiro.setCodigoVoucher(codigoVoucher);
        retiro.setEstado("RETIRADO");
        retiro.setFechaRetiro(fechaRetiro);

        retiroDocumentoRepository.save(retiro);

        // Cambiar estado del documento
        documento.setEstadoDocumento("RETIRADO");
        documentoRepository.save(documento);

        // Generar PDF del voucher
        byte[] pdfBytes = pdfVoucherService.generarVoucherDesdeDocumento(
                documento,
                request.getNombrePersona(),
                request.getMotivo(),
                codigoVoucher,
                fechaRetiro
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition
                .inline()
                .filename("voucher-" + codigoVoucher + ".pdf")
                .build());

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    // ========= 3.b) GENERAR VOUCHER MÚLTIPLE (carrito) ==========
    @PostMapping("/voucher-multiple")
    public ResponseEntity<byte[]> generarVoucherMultiple(
            @RequestBody VoucherMultipleRequest request
    ) throws DocumentException {

        // 1) Validar IDs
        var ids = request.getIdsEfectivos();
        if (ids == null || ids.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "No se recibieron documentos para retirar");
        }

        String nombrePersona = request.getNombrePersona();
        String motivo = request.getMotivo();
        if (nombrePersona == null || nombrePersona.isBlank()) {
            nombrePersona = "Sin nombre";
        }
        if (motivo == null) {
            motivo = "";
        }

        java.util.List<RetiroDocumento> retiros = new java.util.ArrayList<>();

        // 2) Buscar documentos
        var documentos = documentoRepository.findAllById(ids);
        if (documentos.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No se encontraron documentos para los IDs enviados");
        }

        LocalDateTime fechaRetiro = LocalDateTime.now();

        // 3) Crear retiros + actualizar estado de cada documento
        //    y generar un código de voucher individual por documento
        for (Documento doc : documentos) {

            String codigoVoucher = "VCH-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

            RetiroDocumento retiro = new RetiroDocumento();
            retiro.setDocumento(doc);
            retiro.setNombrePersona(nombrePersona);
            retiro.setObservaciones(motivo);
            retiro.setCodigoVoucher(codigoVoucher);
            retiro.setEstado("RETIRADO");
            retiro.setFechaRetiro(fechaRetiro);

            retiroDocumentoRepository.save(retiro);
            retiros.add(retiro);

            doc.setEstadoDocumento("RETIRADO");
            documentoRepository.save(doc);
        }

        // 4) Generar PDF resumen usando el servicio
        byte[] pdfBytes = pdfVoucherService.generarVoucherMultiple(
                retiros,
                nombrePersona,
                motivo,
                fechaRetiro
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.inline().filename("voucher-multiple.pdf").build()
        );

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    // ========= 4) DESCARGAR DOCUMENTO DIGITAL (Y REGISTRAR DESCARGA) ==========
    @GetMapping("/{id}/descargar")
    public ResponseEntity<Resource> descargarDigital(
            @PathVariable Long id,
            @RequestParam("nombrePersona") String nombrePersona
    ) throws IOException {

        Documento documento = documentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Documento no encontrado"));

        String ruta = documento.getRutaDigital();
        if (ruta == null || ruta.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Este documento no tiene archivo digital disponible");
        }

        Path path = Paths.get(ruta);
        if (!Files.exists(path)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El archivo digital no existe en el servidor");
        }

        // Registrar descarga
        DescargaDocumento descarga = new DescargaDocumento();
        descarga.setDocumento(documento);
        descarga.setNombrePersona(
                nombrePersona != null && !nombrePersona.isBlank()
                        ? nombrePersona
                        : "Desconocido"
        );
        descarga.setFechaDescarga(LocalDateTime.now());
        descargaDocumentoRepository.save(descarga);

        byte[] fileData = Files.readAllBytes(path);
        ByteArrayResource resource = new ByteArrayResource(fileData);

        String contentType = Files.probeContentType(path);
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + path.getFileName().toString() + "\"")
                .body(resource);
    }

    // ========= 5) SUBIR / ASOCIAR DOCUMENTO DIGITAL (Y REGISTRAR SUBIDA) ==========
    @PostMapping("/{id}/digital")
    public ResponseEntity<String> subirDigital(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "nombrePersona", required = false) String nombrePersona
    ) throws IOException {

        Documento documento = documentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Documento no encontrado"));

        if (file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El archivo recibido está vacío");
        }

        // Carpeta donde se guardarán los archivos en el servidor
        Path uploadsDir = Paths.get("uploads").toAbsolutePath().normalize();
        Files.createDirectories(uploadsDir);

        // Nombre de archivo ordenado y único
        String originalName = file.getOriginalFilename();
        String extension = "";
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf("."));
        }

        String sanitizedDocName = (documento.getNombre() != null)
                ? documento.getNombre().replaceAll("[^a-zA-Z0-9-_]", "_")
                : "documento";

        String sanitizedBarco = (documento.getBarco() != null)
                ? documento.getBarco().replaceAll("[^a-zA-Z0-9-_]", "_")
                : "general";

        String fileName = sanitizedBarco + "__" + sanitizedDocName + "__" + id + extension;

        Path filePath = uploadsDir.resolve(fileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Guardamos la ruta en el documento
        documento.setRutaDigital(filePath.toString());
        documentoRepository.save(documento);

        // Registrar subida en la tabla subidas_documento
        SubidaDocumento subida = new SubidaDocumento();
        subida.setDocumento(documento);
        subida.setNombrePersona(
                nombrePersona != null && !nombrePersona.isBlank() ? nombrePersona : "Desconocido");
        subida.setArchivoOriginal(originalName != null ? originalName : "sin_nombre");
        subida.setArchivoServidor(fileName);
        subida.setFechaSubida(LocalDateTime.now());
        subidaDocumentoRepository.save(subida);

        return ResponseEntity.ok("Archivo digital subido correctamente.");
    }

    // ========= 6) IMPORTAR INVENTARIO DESDE EXCEL ==========
    @PostMapping("/importar-inventario")
    public ResponseEntity<String> importarInventario(@RequestParam("file") MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes adjuntar un archivo Excel en el parámetro 'file'."
            );
        }

        int creados = inventarioImportService.importarDesdeExcel(file);

        return ResponseEntity.ok(
                "Importación completada. Se crearon " + creados + " documentos desde el inventario."
        );
    }
}