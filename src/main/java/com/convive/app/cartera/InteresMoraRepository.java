package com.convive.app.cartera;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InteresMoraRepository extends JpaRepository<InteresMora, Long> {

    boolean existsByCuotaIdAndCausadoEn(Long cuotaId, java.time.LocalDate causadoEn);

    /** Intereses con saldo de una unidad, del mas antiguo al mas reciente (regla de negocio 17). */
    @Query("select i from InteresMora i where i.cuota.unidad.id = :unidadId and i.saldo > 0 "
            + "order by i.causadoEn asc, i.id asc")
    List<InteresMora> pendientesDeUnidad(@Param("unidadId") Long unidadId);

    @Query("select i from InteresMora i where i.saldo > 0")
    List<InteresMora> pendientes();

    @Query("select i from InteresMora i where i.cuota.unidad.id = :unidadId order by i.causadoEn desc, i.id desc")
    List<InteresMora> deUnidad(@Param("unidadId") Long unidadId);
}
