package com.convive.app.unidades;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UnidadRepository extends JpaRepository<Unidad, Long> {

    List<Unidad> findAllByOrderByTorreAscNumeroAsc();

    List<Unidad> findByActivaTrueOrderByTorreAscNumeroAsc();

    Optional<Unidad> findByTorreIgnoreCaseAndNumeroIgnoreCase(String torre, String numero);

    /** Suma de los coeficientes de todas las unidades; null si aun no hay ninguna. */
    @Query("select sum(u.coeficiente) from Unidad u")
    BigDecimal sumaCoeficientes();

    /** Suma de los coeficientes de todas las unidades menos una (para editar). */
    @Query("select sum(u.coeficiente) from Unidad u where u.id <> :excluirId")
    BigDecimal sumaCoeficientesExcepto(@Param("excluirId") Long excluirId);
}
