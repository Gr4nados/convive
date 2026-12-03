package com.convive.app.convivencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ZonaComunRepository extends JpaRepository<ZonaComun, Long> {

    List<ZonaComun> findAllByOrderByNombreAsc();

    Optional<ZonaComun> findByNombreIgnoreCase(String nombre);
}
