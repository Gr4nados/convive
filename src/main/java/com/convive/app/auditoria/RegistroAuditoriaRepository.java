package com.convive.app.auditoria;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {

    List<RegistroAuditoria> findByAccionOrderByFechaDesc(String accion);

    /** Consulta con filtros; los filtros vacios llegan como valores neutros, nunca null. */
    @Query("select r from RegistroAuditoria r where lower(r.usuarioCorreo) like lower(concat('%', :usuario, '%')) "
            + "and r.accion like concat('%', :accion, '%') and r.fecha >= :desde and r.fecha < :hasta "
            + "order by r.fecha desc, r.id desc")
    List<RegistroAuditoria> buscar(@Param("usuario") String usuario, @Param("accion") String accion,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, Pageable pagina);
}
