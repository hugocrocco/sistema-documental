package cl.humboldt.sistema_documental.service;

import cl.humboldt.sistema_documental.model.Documento;
import cl.humboldt.sistema_documental.repository.DocumentoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Row;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Service
public class InventarioImportService {

    private final DocumentoRepository documentoRepository;

    public InventarioImportService(DocumentoRepository documentoRepository) {
        this.documentoRepository = documentoRepository;
    }

    /**
     * Importa todo el inventario desde el Excel original con varias pestañas.
     * Recorre solo las hojas que comienzan con "Nivel" (Nivel 1, Nivel 2, etc.)
     * y salta hojas de resumen.
     */
    public int importarDesdeExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("No se recibió archivo para importar.");
        }

        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {

            int totalCreados = 0;

            // Recorremos todas las hojas y solo procesamos las que son de niveles
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                if (sheet == null) continue;

                String sheetName = sheet.getSheetName();
                if (sheetName == null) continue;

                String nombreLower = sheetName.toLowerCase();
                // solo procesamos hojas que empiezan con "nivel" (Nivel 1, Nivel 2, ...)
                if (!nombreLower.startsWith("nivel")) {
                    continue; // saltamos resumen u otras hojas
                }

                totalCreados += importarHoja(sheet);
            }

            return totalCreados;

        } catch (IOException e) {
            throw new RuntimeException("Error leyendo el archivo Excel.", e);
        } catch (Exception e) {
            throw new RuntimeException("Error al importar el inventario: " + e.getMessage(), e);
        }
    }

    /**
     * Importa una hoja individual (un nivel de la bodega).
     * En tu archivo, la fila 2 (índice 1) es la fila de cabecera.
     */
    private int importarHoja(Sheet sheet) {
        if (sheet.getPhysicalNumberOfRows() < 3) {
            return 0; // nada útil
        }

        int headerRowIndex = 1; // fila de cabecera (0-based)
        Row headerRow = sheet.getRow(headerRowIndex);
        if (headerRow == null) {
            return 0;
        }

        Map<String, Integer> colIndex = buildColumnIndex(headerRow);

        // Columnas que intentaremos usar (algunas opcionales)
        Integer idxBodega       = colIndex.get("bodega");
        Integer idxNombreBarco  = colIndex.get("nombrebarco");
        Integer idxCaja         = colIndex.get("caja");
        Integer idxTipoDoc      = colIndex.get("tipodocumento");
        Integer idxDocumentos   = colIndex.get("documentos");
        Integer idxDescripcion  = colIndex.get("descripcion");
        Integer idxAstillero    = colIndex.get("astillero");
        Integer idxYardNo       = colIndex.get("yardno");
        Integer idxNoEnCaja     = colIndex.get("noencaja");

        // Requisito mínimo: tener al menos la columna de "Documentos" o "Descripcion"
        if (idxDocumentos == null && idxDescripcion == null) {
            // No tiene estructura de detalle que nos sirva, saltamos esta hoja
            return 0;
        }

        int creados = 0;

        for (int r = headerRowIndex + 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            String codigo      = getCellString(row, idxDocumentos);
            String descripcion = getCellString(row, idxDescripcion);

            // si no hay ni código ni descripción, consideramos la fila vacía
            if ((codigo == null || codigo.isBlank()) &&
                (descripcion == null || descripcion.isBlank())) {
                continue;
            }

            String caja        = getCellString(row, idxCaja);
            String nombreBarco = getCellString(row, idxNombreBarco);
            String tipoDoc     = getCellString(row, idxTipoDoc);
            String bodega      = getCellString(row, idxBodega);
            String astillero   = getCellString(row, idxAstillero);
            String yardNo      = getCellString(row, idxYardNo);
            String noEnCaja    = getCellString(row, idxNoEnCaja);

            // Valores por defecto
            if (nombreBarco == null || nombreBarco.isBlank()) {
                nombreBarco = "BASTOS 1";   // barco único de esta bodega
            }
            if (bodega == null || bodega.isBlank()) {
                bodega = "98";             // toda esta planilla es de la bodega 98
            }

            Documento doc = new Documento();

            doc.setCodigo(codigo);

            // Usamos la descripción como nombre amigable; si no hay, usamos el código
            if (descripcion != null && !descripcion.isBlank()) {
                doc.setNombre(descripcion);
            } else {
                doc.setNombre(codigo);
            }

            // Guardamos también la descripción tal cual viene del Excel
            doc.setDescripcion(descripcion);

            doc.setBarco(nombreBarco);
            doc.setTipo(tipoDoc);          // Manual / Plano / Certificado, etc, según Excel
            doc.setAstillero(astillero);
            doc.setYardNo(yardNo);

            // Construimos una ubicación legible
            // Ejemplo: B98 - Nivel 1 - Caja X - N° 3
            StringBuilder ubicacion = new StringBuilder();
            ubicacion.append("B").append(bodega);
            ubicacion.append(" - ").append(sheet.getSheetName());
            if (caja != null && !caja.isBlank()) {
                ubicacion.append(" - Caja ").append(caja.trim());
            }
            if (noEnCaja != null && !noEnCaja.isBlank()) {
                ubicacion.append(" - N° ").append(noEnCaja.trim());
            }
            doc.setUbicacion(ubicacion.toString());

            // Todos entran inicialmente como DISPONIBLE
            doc.setEstadoDocumento("DISPONIBLE");

            documentoRepository.save(doc);
            creados++;
        }

        return creados;
    }

    /**
     * Construye un mapa nombreDeColumnaNormalizado -> índice de columna.
     * No lanza error si falta alguna columna; simplemente no la agrega al mapa.
     */
    private Map<String, Integer> buildColumnIndex(Row headerRow) {
        Map<String, Integer> map = new HashMap<>();
        if (headerRow == null) return map;

        short lastCell = headerRow.getLastCellNum();
        for (int c = 0; c < lastCell; c++) {
            Cell cell = headerRow.getCell(c);
            if (cell == null) continue;

            String raw;
            try {
                raw = cell.getStringCellValue();
            } catch (Exception e) {
                continue;
            }
            if (raw == null) continue;

            String key = normalizeHeader(raw);
            if (!key.isBlank()) {
                map.put(key, c);
            }
        }
        return map;
    }

    private String normalizeHeader(String s) {
        if (s == null) return "";
        String lower = s.trim().toLowerCase();
        // Quitamos espacios y tildes sencillas
        lower = lower
                .replace(" ", "")
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u")
                .replace("ñ", "n");
        return lower;
    }

    private String getCellString(Row row, Integer idx) {
        if (row == null || idx == null) return null;
        Cell cell = row.getCell(idx);
        if (cell == null) return null;

        return switch (cell.getCellType()) {
            case STRING -> {
                String v = cell.getStringCellValue();
                yield v != null ? v.trim() : null;
            }
            case NUMERIC -> {
                double n = cell.getNumericCellValue();
                if (Math.floor(n) == n) {
                    yield String.valueOf((long) n);
                } else {
                    yield String.valueOf(n);
                }
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> {
                try {
                    String v = cell.getStringCellValue();
                    if (v != null && !v.isBlank()) {
                        yield v.trim();
                    }
                } catch (IllegalStateException ignore) {
                    try {
                        double n = cell.getNumericCellValue();
                        if (Math.floor(n) == n) {
                            yield String.valueOf((long) n);
                        } else {
                            yield String.valueOf(n);
                        }
                    } catch (Exception e) {
                        // ignoramos y devolvemos null
                    }
                }
                yield null;
            }
            default -> null;
        };
    }
}