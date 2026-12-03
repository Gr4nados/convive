package com.convive.app.cartera;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GeneracionCuotasRepository extends JpaRepository<GeneracionCuotas, Long> {

    boolean existsByPeriodo(LocalDate periodo);

    List<GeneracionCuotas> findAllByOrderByPeriodoDesc();
}
