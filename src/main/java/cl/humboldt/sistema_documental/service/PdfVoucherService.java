package cl.humboldt.sistema_documental.service;

import cl.humboldt.sistema_documental.model.Documento;
import cl.humboldt.sistema_documental.model.RetiroDocumento;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class PdfVoucherService {

    // 1) Voucher al momento de buscar el DOCUMENTO
    public byte[] generarVoucherDesdeDocumento(
            Documento documento,
            String nombrePersona,
            String motivo,
            String codigoVoucher,
            LocalDateTime fechaRetiro
    ) throws DocumentException {

        Document pdf = new Document(PageSize.A5);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(pdf, out);

        pdf.open();

        Font tituloFont = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
        Font labelFont  = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
        Font valueFont  = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL);

        String fechaTexto = fechaRetiro.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

        Paragraph titulo = new Paragraph("VOUCHER DE RETIRO DE DOCUMENTO", tituloFont);
        titulo.setAlignment(Element.ALIGN_CENTER);
        pdf.add(titulo);

        pdf.add(new Paragraph("\nSistema Gestión Documental Técnico - Humboldt"));

        pdf.add(par("Código Voucher: ", codigoVoucher, labelFont, valueFont));
        pdf.add(par("Documento: ", documento.getNombre(), labelFont, valueFont));
        pdf.add(par("Código Documento: ", documento.getCodigo(), labelFont, valueFont));
        pdf.add(par("Ubicación Física: ", documento.getUbicacion(), labelFont, valueFont));
        pdf.add(par("Barco/Sistema: ", documento.getBarco(), labelFont, valueFont));

        pdf.add(par("Fecha Retiro: ", fechaTexto, labelFont, valueFont));
        pdf.add(par("Retirado por: ", nombrePersona, labelFont, valueFont));
        pdf.add(par("Motivo del Retiro: ", motivo, labelFont, valueFont));

        pdf.add(new Paragraph("\n\nFirma Responsable: ______________________"));

        pdf.close();
        return out.toByteArray();
    }

    // 2) Voucher desde un RETIRO ya registrado (para /api/retiros/{id}/voucher)
    public ByteArrayInputStream generarVoucherPDF(RetiroDocumento retiro) throws DocumentException {
        Document pdf = new Document(PageSize.A5);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(pdf, out);

        pdf.open();

        Font tituloFont = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
        Font labelFont  = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
        Font valueFont  = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL);

        String codigo = retiro.getCodigoVoucher() != null && !retiro.getCodigoVoucher().isEmpty()
                ? retiro.getCodigoVoucher()
                : "VCH-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        String fechaRetiro = retiro.getFechaRetiro() != null
                ? retiro.getFechaRetiro().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                : "-";

        String fechaDevolucion = retiro.getFechaDevolucion() != null
                ? retiro.getFechaDevolucion().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                : "-";

        Paragraph titulo = new Paragraph("VOUCHER DE RETIRO DE DOCUMENTO", tituloFont);
        titulo.setAlignment(Element.ALIGN_CENTER);
        pdf.add(titulo);

        pdf.add(new Paragraph("\nSistema Gestión Documental Técnico - Humboldt"));

        Documento doc = retiro.getDocumento();

        pdf.add(par("Código Voucher: ", codigo, labelFont, valueFont));
        if (doc != null) {
            pdf.add(par("Documento: ", doc.getNombre(), labelFont, valueFont));
            pdf.add(par("Código Documento: ", doc.getCodigo(), labelFont, valueFont));
            pdf.add(par("Ubicación Física: ", doc.getUbicacion(), labelFont, valueFont));
            pdf.add(par("Barco/Sistema: ", doc.getBarco(), labelFont, valueFont));
        }

        pdf.add(par("Retirado por: ", retiro.getNombrePersona(), labelFont, valueFont));
        pdf.add(par("Fecha Retiro: ", fechaRetiro, labelFont, valueFont));
        pdf.add(par("Fecha Devolución: ", fechaDevolucion, labelFont, valueFont));
        pdf.add(par("Estado: ", retiro.getEstado(), labelFont, valueFont));

        pdf.add(new Paragraph("\nObservaciones:", labelFont));
        pdf.add(new Paragraph(
                retiro.getObservaciones() != null ? retiro.getObservaciones() : "",
                valueFont
        ));

        pdf.add(new Paragraph("\n\nFirma Responsable: ______________________"));

        pdf.close();
        return new ByteArrayInputStream(out.toByteArray());
    }

    private Paragraph par(String label, String value, Font labelFont, Font valueFont) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label, labelFont));
        p.add(new Chunk(value != null ? value : "-", valueFont));
        return p;
    }

    public byte[] generarVoucherMultiple(
            java.util.List<RetiroDocumento> retiros,
            String nombrePersona,
            String motivo,
            LocalDateTime fechaRetiro
    ) throws DocumentException {

        try (var baos = new ByteArrayOutputStream()) {

            Document pdf = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(pdf, baos);
            pdf.open();

            // Título
            Font tituloFont = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD);
            Paragraph titulo = new Paragraph("VOUCHER MÚLTIPLE DE RETIRO DE DOCUMENTOS", tituloFont);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(12f);
            pdf.add(titulo);

            // Datos generales
            Font normal = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
            String fechaTexto = fechaRetiro != null
                    ? fechaRetiro.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "-";

            pdf.add(new Paragraph("Persona que retira: " + nullSafe(nombrePersona), normal));
            pdf.add(new Paragraph("Motivo general: " + nullSafe(motivo), normal));
            pdf.add(new Paragraph("Fecha de retiro: " + fechaTexto, normal));

            pdf.add(Chunk.NEWLINE);

            // Tabla con los documentos y su código de devolución
            // Código doc., Nombre, Ubicación Física, Barco, Estado, Código devolución
            PdfPTable tabla = new PdfPTable(6);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{14, 28, 28, 16, 12, 18});

            Font headerFont = new Font(Font.FontFamily.HELVETICA, 9, Font.BOLD);
            tabla.addCell(new Phrase("Código doc.", headerFont));
            tabla.addCell(new Phrase("Nombre documento", headerFont));
            tabla.addCell(new Phrase("Ubicación Física", headerFont));
            tabla.addCell(new Phrase("Barco/Sistema", headerFont));
            tabla.addCell(new Phrase("Estado", headerFont));
            tabla.addCell(new Phrase("Código devolución", headerFont));

            for (RetiroDocumento retiro : retiros) {
                Documento doc = retiro.getDocumento();

                String codigoDoc = (doc != null) ? nullSafe(doc.getCodigo()) : "";
                String nombreDoc = (doc != null) ? nullSafe(doc.getNombre()) : "";
                String ubicacion = (doc != null) ? nullSafe(doc.getUbicacion()) : "";
                String barco = (doc != null) ? nullSafe(doc.getBarco()) : "";
                String estado = nullSafe(retiro.getEstado() != null ? retiro.getEstado() : "RETIRADO");
                String codigoDevolucion = nullSafe(retiro.getCodigoVoucher());

                tabla.addCell(new Phrase(codigoDoc, normal));
                tabla.addCell(new Phrase(nombreDoc, normal));
                tabla.addCell(new Phrase(ubicacion, normal));
                tabla.addCell(new Phrase(barco, normal));
                tabla.addCell(new Phrase(estado, normal));
                tabla.addCell(new Phrase(codigoDevolucion, normal));
            }

            pdf.add(tabla);

            pdf.add(Chunk.NEWLINE);
            pdf.add(new Paragraph("Firma responsable: ____________________________", normal));

            pdf.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new DocumentException(e);
        }
    }

    // pequeño helper opcional dentro del servicio
    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}