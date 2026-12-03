package com.convive.app.cartera;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CuotaRepository extends JpaRepository<Cuota, Long> {

    List<Cuota> findByGeneracionIdOrderByUnidadTorreAscUnidadNumeroAsc(Long generacionId);

    List<Cuota> findByUnidadIdOrderByPeriodoDesc(Long unidadId);

    /** Cuotas con saldo de una unidad, de la mas antigua a la mas reciente (regla de negocio 17). */
    @Query("select c from Cuota c where c.unidad.id = :unidadId and c.saldo > 0 order by c.periodo asc, c.id asc")
    List<Cuota> pendientesDeUnidad(@Param("unidadId") Long unidadId);

    /** Todas las cuotas con saldo, para el resumen de cartera. */
    @Query("select c from Cuota c where c.saldo > 0 order by c.unidad.torre, c.unidad.numero, c.periodo")
    List<Cuota> pendientes();

    /** RF-22: cuotas vencidas de una unidad (saldo pendiente y vencimiento anterior a hoy). */
    @Query("select count(c) from Cuota c where c.unidad.id = :unidadId and c.saldo > 0 and c.vence < :hoy")
    long contarVencidasDeUnidad(@Param("unidadId") Long unidadId, @Param("hoy") LocalDate hoy);

    @Query("select count(c) from Cuota c where c.saldo > 0 and c.vence < :hoy")
    long contarVencidas(@Param("hoy") LocalDate hoy);

    @Query("select coalesce(sum(c.saldo), 0) from Cuota c")
    BigDecimal saldoTotal();
}
