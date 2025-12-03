package cl.humboldt.sistema_documental.controller;

import cl.humboldt.sistema_documental.model.RetiroDocumento;
import cl.humboldt.sistema_documental.repository.RetiroDocumentoRepository;
import cl.humboldt.sistema_documental.service.PdfVoucherService;
import com.itextpdf.text.DocumentException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import cl.humboldt.sistema_documental.model.Documento;
import cl.humboldt.sistema_documental.repository.DocumentoRepository;

@RestController
@RequestMapping("/api/retiros")
@CrossOrigin(origins = "*")
public class RetiroDocumentoController {

    private final RetiroDocumentoRepository retiroDocumentoRepository;
    private final DocumentoRepository documentoRepository;
    private final PdfVoucherService pdfVoucherService;

    public RetiroDocumentoController(RetiroDocumentoRepository retiroDocumentoRepository,
                                     DocumentoRepository documentoRepository,
                                     PdfVoucherService pdfVoucherService) {
        this.retiroDocumentoRepository = retiroDocumentoRepository;
        this.documentoRepository = documentoRepository;
        this.pdfVoucherService = pdfVoucherService;
    }

    // ============ 1) LISTAR TODOS LOS RETIROS ============

    @GetMapping
    public List<RetiroDocumento> listarRetiros() {
        return retiroDocumentoRepository.findAll();
    }

    // ============ 2) GENERAR PDF DESDE UN RETIRO EXISTENTE ============

    @GetMapping("/{id}/voucher")
    public ResponseEntity<byte[]> generarVoucherDesdeRetiro(@PathVariable Long id)
            throws DocumentException, IOException {

        RetiroDocumento retiro = retiroDocumentoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Retiro no encontrado"));

        ByteArrayInputStream pdfStream = pdfVoucherService.generarVoucherPDF(retiro);
        byte[] pdfBytes = pdfStream.readAllBytes();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData(
                "inline",
                "voucher-" + retiro.getCodigoVoucher() + ".pdf"
        );

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    // ============ 3) MARCAR COMO DEVUELTO POR CÓDIGO DE VOUCHER ============

    @PutMapping("/devolver")
    public ResponseEntity<String> devolverPorVoucher(@RequestParam("voucher") String codigoVoucher) {

        RetiroDocumento retiro = retiroDocumentoRepository
                .findByCodigoVoucher(codigoVoucher)
                .orElseThrow(() -> new RuntimeException("No se encontró un retiro con ese código de voucher"));

        // Si ya está devuelto, avisamos
        if ("DEVUELTO".equalsIgnoreCase(retiro.getEstado())) {
            return ResponseEntity
                    .badRequest()
                    .body("El documento ya figura como DEVUELTO en el sistema.");
        }

        // 1) Actualizar el retiro
        retiro.setEstado("DEVUELTO");
        retiro.setFechaDevolucion(LocalDateTime.now());
        retiroDocumentoRepository.save(retiro);

        // 2) Actualizar el documento asociado
        Documento doc = retiro.getDocumento();
        if (doc != null) {
            doc.setEstadoDocumento("DISPONIBLE");
            documentoRepository.save(doc);
        }

        return ResponseEntity.ok("Documento marcado como DEVUELTO correctamente.");
    }

    // ============ 4) RESET: BORRAR RETIROS Y PONER DOCUMENTOS DISPONIBLES ============

    @DeleteMapping("/reset")
    public ResponseEntity<String> resetRetirosYEstados() {

        // 1) Borrar todos los retiros
        retiroDocumentoRepository.deleteAll();

        // 2) Poner todos los documentos como DISPONIBLE
        List<Documento> documentos = documentoRepository.findAll();
        for (Documento d : documentos) {
            d.setEstadoDocumento("DISPONIBLE");
        }
        documentoRepository.saveAll(documentos);

        return ResponseEntity.ok("Se eliminaron todos los retiros y se pusieron todos los documentos en estado DISPONIBLE.");
    }
}