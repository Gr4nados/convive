package com.convive.app.cartera;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** RNF-10: el siguiente numero de recibo sale de la secuencia de la base de datos. */
    @Query(value = "select nextval('recibo_seq')", nativeQuery = true)
    Long siguienteRecibo();

    List<Pago> findTop20ByOrderByFechaDesc();

    List<Pago> findByUnidadIdOrderByFechaDesc(Long unidadId);
}
