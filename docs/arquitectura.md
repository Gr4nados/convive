# Convive · Documentación técnica

Este documento explica cómo está construido Convive: sus módulos, cómo atiende una petición, la seguridad, el modelo de
datos y la configuración. Para qué hace el sistema, ver las especificaciones (`spec-sprint-1.md` a `spec-sprint-3.md`);
para usarlo, el [manual de usuario](manual-de-usuario.md); para la relación entre requisitos y pruebas, la
[matriz de trazabilidad](trazabilidad.md).

## 1. Visión general

Convive es un **monolito modular** hecho con Spring Boot. Todas las pantallas se generan en el servidor con Thymeleaf; el
navegador solo recibe HTML (no hay API REST ni JSON). Los datos viven en PostgreSQL y el esquema lo crea Flyway.

```mermaid
flowchart LR
    N[Navegador] -- HTTP / formularios --> S[Spring Security<br/>login, CSRF, permisos por rol]
    S --> C[Controladores<br/>reglas de negocio]
    C --> R[Repositorios<br/>Spring Data JPA]
    R --> DB[(PostgreSQL)]
    C --> V[Vistas Thymeleaf<br/>+ Bootstrap]
    V --> N
    C --> PDF[OpenPDF<br/>recibos y comprobantes]
    C --> QR[ZXing<br/>QR de pases]
    C --> M[Notificador<br/>correo o registro]
    T[Tarea programada 00:05<br/>MoraProceso] --> R
```

| Aspecto | Decisión |
|---|---|
| Lenguaje y plataforma | Java 21, Spring Boot 4.1.2, Maven |
| Capas | Controlador → Repositorio. **No hay clases `*Service`**: las reglas de negocio viven en el controlador de cada módulo (constitución, sección 4) |
| Vistas | Thymeleaf + Bootstrap 5, Bootstrap Icons y tipografía Plus Jakarta Sans (desde CDN) |
| Base de datos | PostgreSQL; migraciones Flyway; Hibernate solo valida el esquema (`ddl-auto=validate`) |
| Fecha y hora | Siempre desde un `Clock` inyectado en la zona `America/Bogota` (RNF-03) |
| Dinero | `BigDecimal` en Java y `NUMERIC(14,2)` en la base, nunca `double` (RNF-09) |
| Prohibido | MongoDB, API REST, H2 / bases en memoria, capa de servicios |

## 2. Módulos

```
com.convive.app
├── acceso        usuarios, roles, login, bloqueo y desbloqueo, seguridad y menú por rol
├── unidades      unidades, coeficientes y vínculos con propietarios y residentes
├── convivencia   zonas comunes y reservas con comprobante PDF
├── cartera       cuotas, pagos, recibos PDF, estado de cuenta, mora, condonaciones y reporte de cartera
├── porteria      visitantes con QR, ingreso por portería y paquetes
├── pqrs          peticiones, quejas, reclamos y sugerencias
├── auditoria     bitácora de acciones y su consulta
└── comun         reloj (Clock), formato de pesos y fechas, parámetros, correo y excepción de reglas de negocio
```

| Módulo | Clases principales | Historias |
|---|---|---|
| `acceso` | `SeguridadConfig`, `ReglasAcceso`, `CargadorUsuarios`, `ControlIntentos`, `ManejadorFalloLogin`, `ManejadorAccesoDenegado`, `UsuarioController`, `LoginController` | HU-01, HU-02, HU-03, HU-19 |
| `unidades` | `UnidadController`, `MisUnidadesController`, `Unidad`, `Vinculo` | HU-04, HU-05 |
| `convivencia` | `ZonaComunController`, `ReservaController`, `ComprobantePdf` | HU-06, HU-10, HU-11 |
| `cartera` | `CuotaController`, `PagoController`, `ReciboPdf`, `EstadoCuentaController`, `MoraProceso`, `MoraController`, `ConfiguracionController`, `CondonacionController`, `ReporteCarteraController` | HU-07 a HU-09, HU-12, HU-13, HU-18 |
| `porteria` | `VisitanteController`, `PorteriaController`, `QrGenerador`, `PaqueteController` | HU-14, HU-15, HU-16 |
| `pqrs` | `PqrsController`, `GestionPqrsController` | HU-17 |
| `auditoria` | `AuditoriaController`, `RegistroAuditoria` | HU-18 (y RF-06, RNF-05, RNF-11, RNF-21) |
| `comun` | `ClockConfig`, `Formato`, `Notificador`, `Parametro`, `ProgramacionConfig`, `ReglaNegocioException` | Transversal |

### Cómo se atiende una petición

1. **Spring Security** revisa la sesión, el token CSRF (RNF-04) y el permiso del rol para esa dirección (RNF-02).
   Si el rol no puede entrar, `ManejadorAccesoDenegado` registra el intento en la auditoría y muestra la página 403 (RF-06).
2. El **controlador** valida el formulario (Bean Validation) y aplica las reglas de negocio. Cuando una regla se incumple
   lanza `ReglaNegocioException`, que se muestra como mensaje de error junto al campo.
3. Los **repositorios** JPA leen y guardan. Las operaciones que cambian varias tablas (un pago, una reserva) van en
   una sola transacción `@Transactional` (RNF-12).
4. El controlador devuelve una **vista Thymeleaf** que usa el fragmento común `fragments/layout.html` (barra superior,
   menú lateral por rol y mensajes de éxito o error).

## 3. Seguridad

| Tema | Cómo se resuelve |
|---|---|
| Inicio de sesión | Formulario de Spring Security en `/login` con correo y contraseña; `CargadorUsuarios` busca por correo sin distinguir mayúsculas |
| Contraseñas | BCrypt (RNF-01); política de mínimo 8 caracteres con letras y números (RNF-07, `PoliticaAcceso`) |
| Permisos por rol | Una sola lista, `ReglasAcceso.REGLAS`, que sirve para proteger las direcciones **y** para armar el menú: lo que el menú muestra es exactamente lo que el servidor permite (RF-05, RNF-02) |
| Bloqueo | `ControlIntentos` cuenta los fallos; al quinto bloquea 15 minutos (RNF-08). Un ingreso correcto reinicia el conteo |
| Mensajes del login | Mensaje genérico ante cualquier fallo (RF-02); aviso "Cuenta bloqueada" solo si la cuenta está bloqueada (regla 41, D-28, `ManejadorFalloLogin`) |
| Desbloqueo | El Administrador desbloquea o asigna una contraseña temporal (HU-19); queda en la auditoría sin la contraseña |
| CSRF | Activo en todos los formularios (RNF-04) |
| Auditoría | Accesos denegados, cambios de usuarios, cuotas, pagos, condonaciones, tasa, ingresos, entregas, respuestas de PQRS y correos fallidos. Solo se consulta (RNF-20) |
| Secretos | Ninguno en el repositorio: la conexión sale de variables de entorno o de `config-local.properties` (ignorado por git) |

### Permisos por rol

| Dirección | Admin. | Contador | Propietario | Residente | Vigilante | Consejo | Revisor |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| `/usuarios` | ✔ | | | | | | |
| `/unidades` (consulta) | ✔ | ✔ | | | ✔ | ✔ | ✔ |
| `/unidades` (registrar, vincular) | ✔ | | | | | | |
| `/zonas` (consulta) | ✔ | | | | | | ✔ |
| `/zonas` (registrar, editar) | ✔ | | | | | | |
| `/mis-unidades`, `/reservas`, `/visitantes`, `/pqrs` | | | ✔ | ✔ | | | |
| `/mi-cuenta` | | | ✔ | | | | |
| `/cuotas`, `/pagos`, `/mora` | | ✔ | | | | | |
| `/configuracion` (tasa de mora) | ✔ | | | | | | |
| `/condonaciones` | | | | | | ✔ | |
| `/cartera` | | ✔ | | | | ✔ | ✔ |
| `/auditoria` | | | | | | | ✔ |
| `/porteria`, `/paquetes` | | | | | ✔ | | |
| `/gestion-pqrs` (consulta) | ✔ | | | | | ✔ | |
| `/gestion-pqrs` (responder) | ✔ | | | | | | |

`/`, `/login`, `/error` y `/css/**` son públicas: sin sesión, `/` muestra la página de presentación.

## 4. Modelo de datos

```mermaid
erDiagram
    USUARIO ||--o{ VINCULO : tiene
    UNIDAD ||--o{ VINCULO : tiene
    UNIDAD ||--o{ CUOTA : recibe
    GENERACION_CUOTAS ||--o{ CUOTA : crea
    CUOTA ||--o{ INTERES_MORA : causa
    UNIDAD ||--o{ PAGO : hace
    PAGO ||--o{ APLICACION_PAGO : se_reparte_en
    CUOTA |o--o{ APLICACION_PAGO : abona
    INTERES_MORA |o--o{ APLICACION_PAGO : abona
    ZONA_COMUN ||--o{ RESERVA : tiene
    UNIDAD ||--o{ RESERVA : hace
    UNIDAD ||--o{ CONDONACION : recibe
    UNIDAD ||--o{ PASE_VISITANTE : autoriza
    UNIDAD ||--o{ PAQUETE : recibe
    USUARIO ||--o{ PQRS : radica
```

| Tabla | Para qué | Campos y restricciones clave | Migración |
|---|---|---|---|
| `usuario` | Cuentas y roles | correo único sin distinguir mayúsculas; `rol` uno de los 7; `intentos_fallidos`, `bloqueado_hasta` | V1 |
| `auditoria` | Bitácora | `usuario_correo`, `accion`, `detalle`, `fecha` (sin llave a `usuario`, para registrar también a quien no tiene sesión) | V1 |
| `unidad` | Apartamentos o casas | `torre` + `numero` únicos; `coeficiente` NUMERIC(7,4) entre 0 y 100; `activa` | V2 |
| `vinculo` | Propietarios y residentes | `tipo` PROPIETARIO o RESIDENTE; `desde`, `hasta` (vacío = activo) | V2 |
| `zona_comun` | Zonas reservables | nombre único; apertura < cierre; aforo y duración máxima > 0; `tarifa` opcional | V3 |
| `generacion_cuotas` | Una generación por mes | `periodo` único y siempre día 1 (RF-14); `presupuesto` > 0 | V5 |
| `cuota` | Cuota ordinaria de una unidad | única por unidad y periodo; `saldo` entre 0 y `valor`; `vence` (día 10) | V5 |
| `interes_mora` | Interés diario | único por cuota y día (RNF-17, V7); `saldo` entre 0 y `valor` | V5, V7 |
| `pago` | Pagos | `recibo_numero` único desde la secuencia `recibo_seq` (RNF-10); `valor` > 0 | V5 |
| `aplicacion_pago` | En qué se gastó cada pago | apunta a una cuota **o** a un interés, nunca a ambos | V5 |
| `reserva` | Reservas | `codigo` único (secuencia `reserva_seq`); inicio < fin; `estado` CONFIRMADA o CANCELADA; `tarifa` copiada | V6 |
| `parametro` | Configuración | `tasa_mora_mensual` = 2.00 al crear la base (D-18) | V7 |
| `condonacion` | Intereses perdonados | `valor` > 0, `motivo`, `aprobada_por`, `fecha` | V7 |
| `pase_visitante` | Pases con QR | `codigo` único (UUID, RNF-19); `fecha_visita`; `ingreso_en` vacío hasta que entra | V7 |
| `paquete` | Paquetes en portería | `recibido_en`; `entregado_en` y `recibido_por_nombre` al entregar | V7 |
| `pqrs` | Solicitudes | `numero` único (secuencia `pqrs_seq`); `tipo`; `estado` RADICADA o RESUELTA; respuesta | V7 |

### Migraciones

| Versión | Contenido | Cuándo se aplica |
|---|---|---|
| V1 – V3 | Acceso, auditoría, unidades, vínculos y zonas comunes (Sprint 1) | Siempre |
| V4 | Administrador inicial `admin@convive.test` | Siempre |
| V5 – V6 | Cartera y reservas (Sprint 2) | Siempre |
| V7 | Sprint 3: parámetros, mora, condonación, pases, paquetes y PQRS | Siempre |
| V100 – V102 | Datos de demostración de los tres sprints, con fechas relativas a hoy | Solo con el perfil `demo` |

Las migraciones corren solas al arrancar y crean todo desde una base vacía (RNF-06). Una base que ya cargó V100–V102
debe seguir usándose con el perfil `demo`.

## 5. Procesos automáticos y librerías

| Proceso | Cómo funciona |
|---|---|
| **Mora diaria** (HU-12) | `MoraProceso` corre con `@Scheduled` a las 00:05 hora de Colombia. Por cada cuota con saldo y vencida causa un interés por día: `saldo × tasa / 100 / 30`, redondeado a 2 decimales. Al arrancar completa los días que faltaron (D-20); la restricción única evita duplicados (RF-27, RNF-17) |
| **Aplicación de pagos** (HU-08) | Primero a los intereses pendientes y luego a las cuotas, de la más antigua a la más reciente; cada abono queda en `aplicacion_pago` |
| **PDF** (OpenPDF) | `ReciboPdf` y `ComprobantePdf` regeneran el documento desde los datos guardados, así que siempre sale igual (regla 25) |
| **QR** (ZXing) | `QrGenerador` dibuja el código del pase como imagen PNG. En portería, el lector escribe el código en un campo de texto (D-23) |
| **Correo** (Spring Mail) | `Notificador` envía con SMTP si `spring.mail.host` está configurado; si no, escribe `Correo simulado …` en el registro (D-26). Si el envío falla, lo anota en la auditoría y sigue (RNF-18) |

## 6. Configuración y ejecución

| Variable | Uso | Por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/convive` |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciales | `postgres` / vacía |
| `SPRING_PROFILES_ACTIVE` | `demo` carga los datos de prueba | ninguno |
| `PORT` | Puerto web | `8080` |
| `SPRING_MAIL_HOST` (opcional) | Servidor SMTP real | vacío → correo simulado |

- **Local:** PostgreSQL instalado, bases `convive` y `convive_test`, credenciales en `config-local.properties` (ver README).
- **Pruebas:** perfil `test`, base `convive_test`, cada prueba se revierte. 114 pruebas JUnit 5 + Mockito.
- **En línea:** Render, con el `Dockerfile` de la raíz y una base PostgreSQL de Render (ADR-001). Docker solo se usa para publicar.
