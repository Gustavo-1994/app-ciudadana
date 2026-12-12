package co.portafolio.ciudadana.repository;

import co.portafolio.ciudadana.domain.Voto;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VotoRepository extends JpaRepository<Voto, Long> {

    boolean existsByReporteIdAndUsuarioId(Long reporteId, Long usuarioId);

    @Query("select v.reporte.id from Voto v where v.usuario.id = :usuarioId and v.reporte.id in :reportes")
    List<Long> votadosPor(@Param("usuarioId") Long usuarioId, @Param("reportes") Collection<Long> reportes);
}
