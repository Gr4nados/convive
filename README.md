# Convive

Administración de conjuntos residenciales en propiedad horizontal.
Proyecto de **Programación en Java** (UTS, docente Julián Barney Jaimes Rincón), hecho por Jhon Alexander Granados Duque
y Lewing Santiago Mendez Trillos con Scrum y Desarrollo Dirigido por Especificaciones (SDD) en 3 sprints.

## Documentos

| Documento | Contenido |
|---|---|
| [Manual de usuario](docs/manual-de-usuario.md) | Cómo usar Convive con cada uno de los 7 roles |
| [Documentación técnica](docs/arquitectura.md) | Arquitectura, módulos, seguridad, permisos por rol, modelo de datos y configuración |
| [Matriz de trazabilidad](docs/trazabilidad.md) | Cada requisito con su historia, su implementación y sus pruebas |
| [Documentación en Word](docs/Convive_Documentacion.docx) | Las tres partes anteriores en un solo documento con formato APA (portada, tabla de contenido y tablas numeradas) |
| [Constitución](docs/constitucion.md) | Reglas del proyecto y tecnología permitida |
| Especificación | [Sprint 1](docs/spec-sprint-1.md) · [Sprint 2](docs/spec-sprint-2.md) · [Sprint 3](docs/spec-sprint-3.md) |
| [Plan de trabajo](docs/Convive_Plan_de_trabajo.docx) | Plan Scrum + SDD de los tres sprints (Word) |
| [ADR-001](docs/adr-001-despliegue-render.md) | Decisión de desplegar en Render con Docker |

## Alcance: 19 historias, 42 requisitos

- **Sprint 1 (HU-01 a HU-06):** inicio y cierre de sesión, 7 roles con menú por rol, bloqueo tras 5 intentos fallidos,
  unidades con coeficiente, propietarios y residentes, zonas comunes y auditoría de accesos denegados.
- **Sprint 2 (HU-07 a HU-11):** cuotas por coeficiente, pagos con recibo en PDF, estado de cuenta, reservas con
  comprobante y cancelación, y el diseño visual de toda la aplicación.
- **Sprint 3 (HU-12 a HU-19):** mora diaria automática, condonación por el Consejo, visitantes con QR, paquetes con aviso
  por correo, PQRS, auditoría y reporte de cartera, desbloqueo de cuentas y contraseña temporal, aviso de
  "cuenta bloqueada" en el inicio de sesión y página de presentación pública.

## Tecnología

Java 21, Spring Boot 4.1.2 (Spring MVC, Data JPA, Security, Scheduling y Mail), Thymeleaf y Bootstrap renderizados en el
servidor, PostgreSQL con Flyway, OpenPDF (recibos y comprobantes) y ZXing (QR). Sin API REST, sin capa de servicios
(controlador → repositorio), sin MongoDB y sin H2.

## Requisitos

- **JDK 21** (o más reciente) y Spring Tools, o cualquier IDE con Maven. Si usas Maven desde la consola, `JAVA_HOME`
  debe apuntar a ese JDK.
- **PostgreSQL** instalado en el computador.

## Preparar la base de datos

En pgAdmin (o `psql`) crea dos bases de datos vacías:

```sql
CREATE DATABASE convive;
CREATE DATABASE convive_test;
```

Flyway crea las tablas solo, al arrancar la aplicación (migraciones `V1` a `V7` en `db/migration`).

## Configurar la conexión

La aplicación lee la conexión de variables de entorno y, si no existen, usa la base local `convive`:

| Variable | Para qué | Valor local por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/convive` |
| `DB_USERNAME` | Usuario | `postgres` |
| `DB_PASSWORD` | Contraseña | (vacía) |
| `SPRING_PROFILES_ACTIVE` | Perfil (`demo` carga los datos de prueba) | ninguno |
| `PORT` | Puerto web | `8080` |

En el computador es más cómodo crear el archivo `config-local.properties` en la raíz del proyecto (junto al `pom.xml`).
Está en `.gitignore`, así que la contraseña nunca se sube al repositorio. Si existe, sus valores ganan sobre las variables `DB_*`.

```properties
spring.datasource.username=postgres
spring.datasource.password=TU_CONTRASEÑA
```

## Ejecutar

1. **Con datos de demostración** (recomendado para probar los 7 roles): en Spring Tools, Run Configurations →
   tu aplicación → pestaña *Arguments* → *Program arguments*: `--spring.profiles.active=demo`.
   La primera vez usa una base `convive` vacía.
2. **Sin datos de demostración:** ejecuta `ConviveApplication` normalmente. Solo existe el administrador.
3. Abre http://localhost:8080. Sin sesión verás la página de presentación; el botón *Ingresar* lleva al login.

> **Importante:** una base que ya cargó los datos demo (`V100` a `V102`) debe seguir abriéndose con el perfil `demo`.
> Sin él, Flyway no encuentra esas migraciones y la aplicación no arranca. Para trabajar sin datos demo, usa otra base vacía.
> Si tu base `convive` tiene datos demo de un sprint anterior, bórrala y créala vacía para que cargue los de los tres sprints.

### Usuarios

| Correo | Rol | Contraseña |
|---|---|---|
| admin@convive.test | Administrador | Admin1234 |
| contador@convive.test | Contador | Demo1234 |
| propietario@convive.test | Propietario | Demo1234 |
| residente@convive.test | Residente | Demo1234 |
| vigilante@convive.test | Vigilante | Demo1234 |
| consejo@convive.test | Miembro del Consejo | Demo1234 |
| revisor@convive.test | Revisor fiscal | Demo1234 |

Solo el administrador existe sin el perfil `demo`. Todos los datos son ficticios.

### Qué probar del Sprint 1

| Entra como | Ruta | Qué ver |
|---|---|---|
| Cualquiera | /login | Un correo o contraseña errados muestran un mensaje genérico, sin decir cuál falló |
| Administrador | /usuarios | Crear un usuario con uno de los 7 roles, editarlo y desactivarlo |
| Administrador | /unidades | Registrar una unidad (la suma de coeficientes no pasa de 100 %) y asociar propietarios y residentes |
| Administrador | /zonas | Registrar una zona común con horario, aforo, duración máxima y tarifa |
| Vigilante | /usuarios | Acceso denegado: la página lo rechaza y queda en la auditoría |

### Qué probar del Sprint 2 (perfil `demo`)

| Entra como | Ruta | Qué ver |
|---|---|---|
| Contador | /cuotas | Generar las cuotas del mes (mes + presupuesto); la 1-101 ya tiene una vencida |
| Contador | /pagos | Registrar un pago a la 1-101 y abrir su recibo en PDF |
| Propietario | /mi-cuenta | Estado de cuenta de sus unidades y recibos propios |
| Propietario | /reservas | Reservar con la 1-102 (sin mora). Con la 1-101 se rechaza por cuotas vencidas |
| Residente | /reservas | Reservar, ver el comprobante y cancelar (24 h de anticipación) |

### Qué probar del Sprint 3 (perfil `demo`)

| Entra como | Ruta | Qué ver |
|---|---|---|
| Administrador | /configuracion | Cambiar la tasa de mora mensual (más de 0 y hasta 10 %) |
| Contador | /mora | Intereses pendientes por unidad; "Calcular mora de hoy" no duplica nada |
| Consejo | /condonaciones | Perdonar los intereses de la 1-101 con un motivo (mínimo 10 caracteres) |
| Contador, Consejo, Revisor | /cartera | Deuda por unidad en 0-30, 31-60 y más de 60 días |
| Propietario o Residente | /visitantes | Autorizar un visitante y ver su código QR |
| Vigilante | /porteria | Escribir el código `demo-pase-hoy` y registrar el ingreso (la segunda vez se rechaza) |
| Vigilante | /paquetes | Registrar un paquete y entregar el de la demo escribiendo quién lo recibe |
| Propietario o Residente | /pqrs | Radicar una solicitud y ver las propias |
| Administrador | /gestion-pqrs | Responder la PQRS radicada (el Consejo solo la consulta) |
| Cualquiera | /login | Fallar 5 veces seguidas con un mismo correo: aparece el aviso "Cuenta bloqueada" (15 minutos) |
| Administrador | /usuarios | Desbloquear esa cuenta (HU-19) o asignarle una contraseña temporal con el botón "Contraseña" |
| Revisor fiscal | /auditoria | Filtrar la bitácora por usuario, acción y fechas |

El cálculo de mora corre solo cada noche a las 00:05 (hora de Colombia) y, al arrancar la aplicación, completa los días que faltaron.

**Correo:** mientras no se configure un servidor SMTP (`spring.mail.host`, o la variable `SPRING_MAIL_HOST`, con su
usuario y contraseña), los avisos de paquetes y de PQRS se escriben en la consola como "Correo simulado".

## Pruebas

Las pruebas de integración usan la base `convive_test` del PostgreSQL local (no la de desarrollo),
y cada prueba se revierte al terminar. En Spring Tools: clic derecho en el proyecto → Run As → JUnit Test.
Con Maven: `mvnw test`. Son 114 pruebas.

## Estructura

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

Todas las pantallas se generan en el servidor con Thymeleaf. No hay API REST.

## Despliegue en Render

La versión en línea corre en Render con el `Dockerfile` de la raíz (ver `docs/adr-001-despliegue-render.md`). Docker
solo se usa para publicar; el desarrollo y las pruebas siguen con el PostgreSQL local.

1. **Base de datos:** en Render, *New → Postgres*. Elige una región y el plan *Free*. Cuando esté lista, copia de
   *Connections* los datos de la **Internal Database URL**: host (`dpg-…-a`), nombre de la base, usuario y contraseña.
2. **Servicio web:** *New → Web Service* → conecta el repositorio de GitHub. *Language*: **Docker**. Usa la **misma región**
   que la base y el plan *Free*.
3. **Variables de entorno** del servicio (*Environment*):

   | Variable | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://HOST:5432/BASE` (host y base de la Internal Database URL) |
   | `DB_USERNAME` | usuario de la base |
   | `DB_PASSWORD` | contraseña de la base |
   | `SPRING_PROFILES_ACTIVE` | `demo` |

   `PORT` la pone Render. No agregues `SPRING_MAIL_HOST`: el correo queda simulado y los avisos se leen en *Logs*.
4. **Desplegar:** *Create Web Service*. En *Logs* debe aparecer `Successfully applied 10 migrations` (V1–V7 y los datos
   demo V100–V102) y luego `Started ConviveApplication`.
5. **Probar los roles:** abre la URL `https://….onrender.com`, ingresa con los usuarios de la tabla anterior y sigue las
   tablas "Qué probar". Los "Correo simulado" de paquetes y PQRS aparecen en *Logs*.

Notas:

- Deja siempre `SPRING_PROFILES_ACTIVE=demo` en esa base: ya tiene aplicadas las migraciones demo (ver la nota de *Ejecutar*).
- Las contraseñas demo son públicas en este README. En línea solo hay datos ficticios.
- En el plan gratuito, el servicio se duerme sin visitas (la primera petición tarda) y la base gratuita vence pasado un
  tiempo; si vence, crea otra y actualiza las variables `DB_*`.
