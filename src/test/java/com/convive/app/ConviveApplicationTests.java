package com.convive.app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** RNF-06: el sistema arranca desde cero y Flyway crea el esquema en una base de datos vacia. */
@SpringBootTest
@ActiveProfiles("test")
class ConviveApplicationTests {

    @Test
    void contextLoads() {
    }
}
