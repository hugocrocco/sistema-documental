package cl.humboldt.sistema_documental.repository;

import cl.humboldt.sistema_documental.model.SubidaDocumento;
import cl.humboldt.sistema_documental.model.Documento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubidaDocumentoRepository extends JpaRepository<SubidaDocumento, Long> {

    List<SubidaDocumento> findByDocumento(Documento documento);
}