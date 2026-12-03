package com.convive.app.convivencia;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /** RNF-10: el codigo de la reserva sale de una secuencia, asi nunca se repite. */
    @Query(value = "select nextval('reserva_seq')", nativeQuery = true)
    Long siguienteCodigo();

    /** Reservas de un dia en una zona, de la mas temprana a la mas tarde. */
    List<Reserva> findByZonaIdAndFechaAndEstadoOrderByHoraInicioAsc(Long zonaId, LocalDate fecha, EstadoReserva estado);

    /** RF-21: reservas que se cruzan con el horario pedido. Si solo se tocan en el borde, no hay cruce (D-13). */
    @Query("select r from Reserva r where r.zona.id = :zonaId and r.fecha = :fecha and r.estado = :estado "
            + "and r.horaInicio < :fin and r.horaFin > :inicio")
    List<Reserva> cruzadas(@Param("zonaId") Long zonaId, @Param("fecha") LocalDate fecha,
            @Param("inicio") LocalTime inicio, @Param("fin") LocalTime fin, @Param("estado") EstadoReserva estado);

    List<Reserva> findByUnidadIdInOrderByFechaDescHoraInicioDesc(Collection<Long> unidadIds);
}
