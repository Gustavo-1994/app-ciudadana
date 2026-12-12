package co.portafolio.ciudadana.repository;

import co.portafolio.ciudadana.domain.CambioEstado;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CambioEstadoRepository extends JpaRepository<CambioEstado, Long> {

    @EntityGraph(attributePaths = "autor")
    List<CambioEstado> findByReporteIdOrderByFechaAscIdAsc(Long reporteId);
}
