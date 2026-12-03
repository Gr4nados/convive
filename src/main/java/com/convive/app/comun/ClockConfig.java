package com.convive.app.comun;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RNF-03: toda fecha y hora del sistema sale de este reloj, con la zona de Colombia.
 * En las pruebas se puede reemplazar por un reloj fijo.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONA = ZoneId.of("America/Bogota");

    @Bean
    public Clock clock() {
        return Clock.system(ZONA);
    }
}
