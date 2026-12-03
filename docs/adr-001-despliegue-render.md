# ADR-001 · Despliegue en Render con Docker

**Fecha:** 2 de diciembre de 2026 · **Estado:** propuesto al PO (Julián Barney Jaimes Rincón)
**Relacionado con:** constitución, sección 3 (Docker prohibido "por ahora", se agrega con un ADR); plan de trabajo, Sprint 3 ("Verificar seguridad, desplegar y tomar la decisión de publicación con el PO").

## Contexto

La versión final de Convive debe quedar en línea para la Review y la decisión de publicación. Render, el servicio elegido, no tiene un entorno nativo de Java: solo publica aplicaciones Java dentro de un contenedor Docker. La constitución dejó Docker fuera del proyecto hasta consultarlo con el PO.

## Decisión

1. Docker se usa **solo para el despliegue**: un `Dockerfile` en la raíz compila el jar y lo ejecuta con Java 21 en Render.
2. El desarrollo y las pruebas no cambian: PostgreSQL instalado en el computador, bases `convive` y `convive_test`, sin Docker ni Testcontainers, y sin H2.
3. La base de datos en línea es un PostgreSQL administrado por Render. Flyway crea el esquema desde cero (RNF-06), igual que en el computador.
4. La configuración sale de variables de entorno, sin secretos en el repositorio (constitución, sección 4): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SPRING_PROFILES_ACTIVE` y `PORT`.
5. El correo sigue simulado en línea (D-26): no se configura `spring.mail.host`, así que los avisos se escriben en el registro del servicio.

## Consecuencias

- No se agrega ninguna dependencia al `pom.xml`, ni se toca el código de negocio.
- Los datos en línea son los mismos datos ficticios del perfil `demo`. Las contraseñas demo están publicadas en el README, así que cualquiera con el enlace puede ingresar; por eso no se cargan datos reales (Ley 1581 de 2012).
- El plan gratuito de Render apaga el servicio tras un rato sin visitas (la primera visita tarda en responder) y la base gratuita vence a los pocos días o semanas, según las condiciones vigentes de Render. Al arrancar, la mora completa sola los días que faltaron (D-20).
