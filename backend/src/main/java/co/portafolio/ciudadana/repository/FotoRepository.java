package co.portafolio.ciudadana.repository;

import co.portafolio.ciudadana.domain.Foto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoRepository extends JpaRepository<Foto, Long> {

    List<Foto> findByReporteIdOrderById(Long reporteId);

    Optional<Foto> findByNombreArchivo(String nombreArchivo);

    Optional<Foto> findFirstByReporteIdOrderById(Long reporteId);
}
