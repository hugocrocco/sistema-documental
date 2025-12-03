package cl.humboldt.sistema_documental.repository;

import cl.humboldt.sistema_documental.model.DescargaDocumento;
import cl.humboldt.sistema_documental.model.Documento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DescargaDocumentoRepository extends JpaRepository<DescargaDocumento, Long> {
    List<DescargaDocumento> findByDocumento(Documento documento);
}