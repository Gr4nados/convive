package com.convive.app.cartera;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CondonacionRepository extends JpaRepository<Condonacion, Long> {

    List<Condonacion> findTop20ByOrderByFechaDesc();
}
