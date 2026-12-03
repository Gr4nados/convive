package com.convive.app.porteria;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaseRepository extends JpaRepository<PaseVisitante, Long> {

    Optional<PaseVisitante> findByCodigo(String codigo);

    List<PaseVisitante> findByUnidadIdInOrderByFechaVisitaDescIdDesc(Collection<Long> unidadIds);

    List<PaseVisitante> findByFechaVisitaOrderByIdDesc(LocalDate fecha);
}
