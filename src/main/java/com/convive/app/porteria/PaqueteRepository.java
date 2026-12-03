package com.convive.app.porteria;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaqueteRepository extends JpaRepository<Paquete, Long> {

    List<Paquete> findByEntregadoEnIsNullOrderByRecibidoEnAsc();

    List<Paquete> findTop10ByEntregadoEnIsNotNullOrderByEntregadoEnDesc();
}
