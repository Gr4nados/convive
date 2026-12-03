package com.convive.app.comun;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas (@Scheduled), como el calculo diario de mora (RF-26). */
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}
