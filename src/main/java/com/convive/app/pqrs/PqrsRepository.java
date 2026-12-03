package com.convive.app.pqrs;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PqrsRepository extends JpaRepository<Pqrs, Long> {

    /** RNF-10: el numero consecutivo sale de una secuencia de la base de datos. */
    @Query(value = "select nextval('pqrs_seq')", nativeQuery = true)
    Long siguienteNumero();

    List<Pqrs> findByUsuarioIdOrderByCreadaEnDesc(Long usuarioId);

    List<Pqrs> findAllByOrderByCreadaEnDesc();
}
