package co.portafolio.ciudadana.repository;

import co.portafolio.ciudadana.domain.Categoria;
import co.portafolio.ciudadana.domain.EstadoReporte;
import co.portafolio.ciudadana.domain.Reporte;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    @EntityGraph(attributePaths = {"autor", "duplicadoDe"})
    @Query("select r from Reporte r where r.id = :id")
    Optional<Reporte> conAutor(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reporte r where r.id = :id")
    Optional<Reporte> bloquear(@Param("id") Long id);

    @EntityGraph(attributePaths = "autor")
    @Query("select r from Reporte r where r.latitud between :latMin and :latMax "
            + "and r.longitud between :lonMin and :lonMax "
            + "and (:categoria is null or r.categoria = :categoria) "
            + "and (:estado is null or r.estado = :estado) order by r.creadoEn desc")
    List<Reporte> enArea(@Param("latMin") double latMin, @Param("latMax") double latMax,
            @Param("lonMin") double lonMin, @Param("lonMax") double lonMax,
            @Param("categoria") Categoria categoria, @Param("estado") EstadoReporte estado);

    @EntityGraph(attributePaths = "autor")
    List<Reporte> findByAutorIdOrderByCreadoEnDesc(Long autorId);
}
