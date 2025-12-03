package cl.humboldt.sistema_documental.repository;

import cl.humboldt.sistema_documental.model.Documento;
import cl.humboldt.sistema_documental.model.RetiroDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RetiroDocumentoRepository extends JpaRepository<RetiroDocumento, Long> {

    // Para el historial: todos los retiros de un documento
    List<RetiroDocumento> findByDocumento(Documento documento);

    // Para devolver por voucher
    Optional<RetiroDocumento> findByCodigoVoucher(String codigoVoucher);
}