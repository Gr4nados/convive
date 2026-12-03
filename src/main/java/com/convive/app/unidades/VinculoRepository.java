package com.convive.app.unidades;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VinculoRepository extends JpaRepository<Vinculo, Long> {

    List<Vinculo> findByUnidadIdOrderByDesdeDesc(Long unidadId);

    @Query("select v from Vinculo v where v.tipo = :tipo and (v.hasta is null or v.hasta >= :hoy)")
    List<Vinculo> activosPorTipo(@Param("tipo") TipoVinculo tipo, @Param("hoy") LocalDate hoy);

    @Query("select count(v) from Vinculo v where v.unidad.id = :unidadId and v.tipo = :tipo "
            + "and (v.hasta is null or v.hasta >= :hoy)")
    long contarActivos(@Param("unidadId") Long unidadId, @Param("tipo") TipoVinculo tipo,
            @Param("hoy") LocalDate hoy);

    @Query("select count(v) from Vinculo v where v.unidad.id = :unidadId and v.usuario.id = :usuarioId "
            + "and v.tipo = :tipo and (v.hasta is null or v.hasta >= :hoy)")
    long contarActivosDeUsuario(@Param("unidadId") Long unidadId, @Param("usuarioId") Long usuarioId,
            @Param("tipo") TipoVinculo tipo, @Param("hoy") LocalDate hoy);

    @Query("select v from Vinculo v where v.usuario.id = :usuarioId and (v.hasta is null or v.hasta >= :hoy) "
            + "order by v.unidad.torre, v.unidad.numero")
    List<Vinculo> activosDeUsuario(@Param("usuarioId") Long usuarioId, @Param("hoy") LocalDate hoy);
}
