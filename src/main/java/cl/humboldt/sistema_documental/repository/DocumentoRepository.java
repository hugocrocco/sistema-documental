package cl.humboldt.sistema_documental.repository;

import cl.humboldt.sistema_documental.model.Documento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentoRepository extends JpaRepository<Documento, Long> {

    // Búsqueda por texto: nombre, código o barco
    List<Documento> findByNombreContainingIgnoreCaseOrCodigoContainingIgnoreCaseOrBarcoContainingIgnoreCase(
            String nombre,
            String codigo,
            String barco
    );
}