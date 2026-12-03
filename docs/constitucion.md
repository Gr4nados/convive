# Constitución del proyecto Convive

**Versión:** 0.2 (borrador para Puerta 0) · **Fecha:** 19 de noviembre de 2026
**Equipo:** Jhon Alexander Granados Duque y Lewing Santiago Mendez Trillos
**Product Owner:** Julián Barney Jaimes Rincón (UTS, Programación en Java)

Este documento fija las reglas que no cambian durante el proyecto. La especificación dice *qué* hace el sistema; esta constitución dice *cómo* trabajamos y qué está permitido. Si algo de aquí choca con una instrucción posterior, gana esta constitución, salvo que el PO apruebe un cambio por escrito.

## 1. Propósito del producto

Convive es una aplicación web para administrar un conjunto residencial en propiedad horizontal: unidades, cuotas y pagos con recibo, reservas de zonas comunes, portería (visitantes y paquetes), PQRS y auditoría. Todo el trabajo usa datos ficticios.

## 2. Principios

1. **La especificación manda.** No se programa nada que no esté en una especificación aprobada por el PO. Si el código necesita algo que la especificación no dice, se detiene el trabajo y se corrige primero la especificación.
2. **Todo es trazable.** Cada requisito (RF-xx, RNF-xx) se enlaza con su historia (HU-xx), su prueba y su tarea. Los commits, ramas y pruebas citan el requisito que cumplen.
3. **Quien hace no valida.** Cada tarea la construye una persona y la valida la otra. Nadie aprueba su propio trabajo.
4. **Cada rol hace solo lo suyo.** Los permisos se comprueban siempre en el servidor, nunca solo ocultando opciones en el menú.
5. **Lo sensible queda auditado.** Los rechazos por permisos, los cambios de usuarios y de cartera dejan registro con quién, cuándo y qué.
6. **Datos ficticios y mínimos.** No se usan datos personales reales (Ley 1581 de 2012) y solo se guarda lo que una historia necesita.

## 3. Tecnología

### Permitida

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Framework con Spring Boot (Spring MVC, Spring Data JPA, Spring Security, Spring Scheduling, Spring Mail) |
| Vistas | Thymeleaf y Bootstrap, generadas en el servidor |
| Base de datos | PostgreSQL, con migraciones Flyway |
| Pruebas | JUnit 5 y Mockito; las pruebas de integración usan el PostgreSQL local, en una base aparte (`convive_test`) |
| Entorno | PostgreSQL instalado en el computador, con las bases `convive` y `convive_test` |
| Librerías | `java.time` con `Clock`, y en sprints posteriores OpenPDF (PDF), ZXing (QR) y Spring Mail (correo) |

### Prohibida

- **MongoDB** ni ninguna base de datos de documentos.
- **API REST**: no se crean `@RestController`, ni `@ResponseBody` para datos, ni endpoints que devuelvan JSON a un cliente. Las páginas se renderizan en el servidor. (Las respuestas HTML parciales de una vista, si se usan, siguen siendo MVC.)
- **H2** ni ninguna base de datos en memoria, tampoco para pruebas.
- **Docker y Testcontainers**, por ahora: el equipo los dejó fuera hasta consultarlo con el PO. Si se aprueban más adelante, se agregan con un ADR.
- Agregar dependencias que no estén en la tabla anterior sin una decisión de arquitectura (ADR) aprobada.

## 4. Convenciones de código

- Arquitectura sin capa de servicios: `controlador` → `repositorio` (Spring Data JPA). Las reglas de negocio viven en el controlador de cada módulo; no se crean clases `*Service`.
- Monolito modular por paquetes: `acceso`, `unidades`, `convivencia`, `cartera`, `auditoria`. Un módulo no usa clases internas de otro.
- Nombres del dominio en español (`Unidad`, `Propietario`, `ZonaComun`); código técnico en inglés cuando sea estándar de Spring (`Controller`, `Repository`).
- Toda fecha y hora se obtiene de un `Clock` inyectado, en la zona `America/Bogota`. Está prohibido llamar a `LocalDate.now()` o `Instant.now()` sin `Clock`.
- Contraseñas con BCrypt. Los secretos (claves, contraseñas de base de datos) van en variables de entorno, nunca en el repositorio.
- Los cambios de esquema se hacen solo con migraciones Flyway, nunca editando tablas a mano.

## 5. Flujo de trabajo

- Una rama por historia (`hu-04-unidades`) y un *pull request* revisado por la otra persona antes de unir a `main`.
- Mensajes de commit con el requisito: `RF-07: registrar unidad con coeficiente`.
- Tablero Kanban con límites WIP (En curso máx. 2, En revisión máx. 2).
- Puertas de aprobación del PO: Puerta 0 (esta constitución), Puerta 1 (especificación), Puerta 2 (plan técnico), Puerta 3 (tareas) y Puerta del cambio.

## 6. Definición de terminado

Una tarea está terminada cuando:

1. Cumple los requisitos EARS de su historia.
2. Tiene pruebas automáticas (unitarias y, cuando toque la base de datos, de integración) que pasan contra PostgreSQL.
3. La otra persona revisó el código y comprobó el comportamiento.
4. Las migraciones Flyway corren desde cero sobre una base de datos vacía.
5. No introduce nada de la lista de tecnología prohibida.
6. La matriz de trazabilidad está actualizada.

## 7. Instrucciones para la IA

Cuando la IA ayude a programar:

1. Solo implementa lo que esté en una especificación aprobada. Si falta información, pregunta; no inventa reglas de negocio.
2. Cita el requisito (RF-xx) en el código nuevo, en las pruebas y en el mensaje de commit.
3. Respeta la tecnología permitida y prohibida de la sección 3. No agrega dependencias por su cuenta.
4. Escribe primero las pruebas derivadas de los requisitos y después el código que las hace pasar.
5. No modifica la especificación ni esta constitución; propone el cambio y espera la aprobación del PO.
6. Cambios pequeños: una historia a la vez, sin refactorizaciones que nadie pidió.
7. Nunca guarda datos reales ni secretos en el repositorio.
