# Especificación de Convive — Sprint 1

**Versión:** 0.2 (borrador para Puerta 1) · **Fecha:** 19 de noviembre de 2026
**Alcance:** HU-01 a HU-06 (acceso por rol, unidades, propietarios y residentes, zonas comunes)
**Estado:** pendiente de aprobación del PO (Julián Barney Jaimes Rincón)

Los requisitos usan la notación EARS (Mavin et al., 2009). Los criterios de aceptación se descartaron (ver sección 9).

## 1. Contexto y alcance

Convive administra un conjunto residencial en propiedad horizontal. En este sprint se construye la base sobre la que se apoyan los siguientes: quién entra al sistema y con qué permisos, qué unidades existen con su coeficiente de copropiedad, quién es propietario o residente de cada una y qué zonas comunes se pueden reservar después.

**Dentro del alcance:** inicio y cierre de sesión, usuarios y 7 roles, menú por rol, unidades, vínculos con propietarios y residentes, zonas comunes y auditoría de los rechazos por permisos.

**Fuera del alcance de este sprint:** cuotas, pagos, recibos, reservas, mora, visitantes, paquetes y PQRS (sprints 2 y 3). También queda fuera la recuperación de contraseña (ver D-03).

## 2. Actores y roles

El sistema tiene 7 roles. Cada usuario tiene exactamente uno.

| Rol | Qué puede hacer en el Sprint 1 |
|---|---|
| Administrador | Crea y desactiva usuarios; asigna roles; registra unidades, vínculos y zonas comunes |
| Contador | Ve su menú; consulta unidades (solo lectura) |
| Propietario | Ve su menú; consulta sus unidades |
| Residente | Ve su menú; consulta sus unidades |
| Vigilante | Ve su menú; consulta unidades (solo lectura) |
| Miembro del Consejo | Ve su menú; consulta unidades (solo lectura) |
| Revisor fiscal | Ve su menú; consulta unidades y zonas comunes (solo lectura) |

> Las columnas de permisos de los sprints 2 y 3 se completan en la versión 1.0 final. Lo que aquí no aparece, el rol no lo puede hacer.

## 3. Glosario

- **Unidad:** apartamento o casa identificada por torre y número.
- **Coeficiente de copropiedad:** porcentaje que le corresponde a la unidad sobre el total del conjunto; sirve para repartir las cuotas.
- **Vínculo:** relación entre una persona y una unidad, de tipo propietario o residente.
- **Zona común:** espacio compartido reservable (salón social, BBQ, gimnasio, etc.).

## 4. Historias y requisitos funcionales

### HU-01 · Iniciar y cerrar sesión
*Como usuario del sistema, quiero iniciar y cerrar sesión con mi correo y contraseña, para acceder a mis opciones de forma segura.* (Hace: Lewing · Valida: Jhon)

- **RF-01** Cuando un usuario envíe su correo y contraseña válidos, el sistema iniciará su sesión y lo llevará a su pantalla de inicio.
- **RF-02** Si el correo o la contraseña son incorrectos, el sistema rechazará el ingreso con un mensaje genérico, sin indicar cuál dato falló.

### HU-02 · Crear usuarios y asignar roles
*Como Administrador, quiero crear usuarios con uno de los 7 roles y desactivar cuentas, para controlar quién usa el sistema.* (Hace: Lewing · Valida: Jhon)

- **RF-03** Cuando el Administrador cree un usuario, el sistema le asignará exactamente uno de los 7 roles y guardará su contraseña cifrada.
- **RF-04** Mientras una cuenta esté desactivada, el sistema impedirá que inicie sesión.

### HU-03 · Menú según el rol
*Como usuario del sistema, quiero ver en el menú solo las opciones de mi rol, para no acceder a lo que no me corresponde.* (Hace: Lewing · Valida: Jhon)

- **RF-05** Cuando un usuario inicie sesión, el sistema le mostrará en el menú solo las opciones permitidas para su rol.
- **RF-06** Si un usuario intenta abrir una página que su rol no permite, el sistema rechazará la acción y la registrará en la auditoría.

### HU-04 · Registrar unidades
*Como Administrador, quiero registrar las unidades con su torre, número y coeficiente de copropiedad, para repartir los costos de forma justa.* (Hace: Jhon · Valida: Lewing)

- **RF-07** Cuando el Administrador registre una unidad, el sistema guardará su torre, su número y su coeficiente de copropiedad.
- **RF-08** Si la suma de los coeficientes de todas las unidades superara el 100 %, el sistema rechazará el registro.

### HU-05 · Asociar propietarios y residentes
*Como Administrador, quiero asociar propietarios y residentes a cada unidad, para saber quién responde por ella y quién la habita.* (Hace: Jhon · Valida: Lewing)

- **RF-09** Cuando el Administrador asocie un propietario o un residente a una unidad, el sistema registrará la relación con su fecha de inicio.
- **RF-10** Mientras una unidad no tenga un propietario activo, el sistema impedirá generarle cuotas y se lo indicará a quien las genera.

### HU-06 · Registrar zonas comunes
*Como Administrador, quiero registrar las zonas comunes con su horario, aforo y duración máxima de reserva, para que las reservas respeten sus reglas.* (Hace: Lewing · Valida: Jhon)

- **RF-11** Cuando el Administrador registre una zona común, el sistema guardará su horario de uso, su aforo y la duración máxima de cada reserva.
- **RF-12** Donde una zona común tenga tarifa, el sistema incluirá su valor en cada reserva de esa zona.

> RF-10 y RF-12 se verifican de punta a punta en el Sprint 2, cuando existan las cuotas y las reservas. En este sprint se prueba que el dato y la regla quedan disponibles (la unidad sin propietario queda marcada, la tarifa se guarda).

## 5. Requisitos no funcionales

Estos requisitos aplican a todo el sistema desde el Sprint 1. No forman parte de los RF de las historias.

- **RNF-01** El sistema deberá guardar las contraseñas cifradas con BCrypt y nunca en texto plano.
- **RNF-02** El sistema deberá comprobar los permisos de cada rol en el servidor en cada petición, no solo en el menú.
- **RNF-03** El sistema deberá obtener toda fecha y hora de un reloj inyectable (`Clock`) con la zona horaria de Colombia (`America/Bogota`).
- **RNF-04** El sistema deberá proteger todos los formularios contra CSRF.
- **RNF-05** Cuando un Administrador cree, edite o desactive un usuario, el sistema registrará en la auditoría quién lo hizo, cuándo y sobre qué cuenta.
- **RNF-06** El sistema deberá poder crear su esquema desde cero, sobre una base de datos PostgreSQL vacía, con migraciones Flyway.
- **RNF-07** Cuando un usuario cree o cambie una contraseña, el sistema exigirá mínimo 8 caracteres con letras y números (D-04).
- **RNF-08** Si un usuario falla 5 veces seguidas al ingresar, el sistema bloqueará su ingreso por 15 minutos, aunque después escriba la contraseña correcta (D-05).

## 6. Reglas de negocio

1. El correo identifica al usuario y no puede repetirse.
2. Cada usuario tiene exactamente un rol.
3. Una cuenta desactivada conserva su historial; no se borra.
4. La combinación torre + número identifica una sola unidad.
5. El coeficiente de cada unidad es mayor que 0 y la suma de todos los coeficientes no supera el 100 %.
6. Una unidad puede tener varios vínculos; para generar cuotas necesita al menos un propietario activo.
7. Una zona común tiene una hora de apertura anterior a su hora de cierre, un aforo mayor que 0 y una duración máxima de reserva mayor que 0.
8. Los datos del sistema son ficticios.
9. Un usuario no puede desactivar su propia cuenta ni cambiar su propio rol.
10. Para ser propietario de una unidad, la persona debe tener el rol Propietario; para ser residente, el rol Propietario o Residente (D-01). Una persona no puede tener dos vínculos activos del mismo tipo con la misma unidad.
11. Las unidades no se borran: se desactivan (D-08). Un vínculo termina poniéndole fecha final.
12. El correo se guarda en minúsculas y sin espacios en los extremos.

## 7. Modelo de datos preliminar

| Entidad | Campos principales |
|---|---|
| `usuario` | id, nombre, correo (único), contrasena_hash, rol, activo, intentos_fallidos, bloqueado_hasta, creado_en |
| `unidad` | id, torre, numero, coeficiente, activa, (torre + numero únicos) |
| `vinculo` | id, unidad_id, usuario_id, tipo (PROPIETARIO o RESIDENTE), desde, hasta |
| `zona_comun` | id, nombre, hora_apertura, hora_cierre, aforo, duracion_maxima_min, tarifa (opcional) |
| `auditoria` | id, usuario_correo, accion, detalle, fecha |

Se refinará en el plan técnico (Puerta 2).

## 8. Datos de arranque

El sistema se entrega con un Administrador inicial creado por una migración Flyway (`admin@convive.test`, contraseña ficticia documentada en el README). Con el perfil `demo` se cargan además un usuario por rol, cuatro unidades y tres zonas comunes de prueba.

## 9. Criterios de aceptación

**Descartados.** El proyecto no incluye criterios de aceptación; cada requisito EARS se verifica con sus pruebas automáticas (JUnit).

## 10. Decisiones pendientes del PO

Cada una trae la opción que usaremos si el PO no indica otra.

| ID | Pregunta | Opción propuesta |
|---|---|---|
| D-01 | ¿Una persona que es propietaria y vive en el conjunto necesita dos cuentas? | No: usa el rol Propietario, que puede hacer todo lo que hace un Residente. El tipo de vínculo (propietario o residente) es independiente del rol del sistema |
| D-02 | ¿Cómo se expresa el coeficiente? | En porcentaje con 4 decimales (por ejemplo, 1,2500 %); la suma total no supera 100 % |
| D-03 | ¿Entra la recuperación de contraseña en el alcance? | No en este sprint; el Administrador restablece contraseñas |
| D-04 | ¿Qué política de contraseña se exige? | Mínimo 8 caracteres, con letras y números |
| D-05 | ¿Se bloquea la cuenta tras intentos fallidos? | Sí: 5 intentos fallidos bloquean el ingreso por 15 minutos |
| D-06 | ¿El horario de una zona común es el mismo todos los días? | Sí, una sola franja diaria |
| D-07 | ¿Puede una unidad tener varios propietarios? | Sí, sin reparto de porcentajes entre ellos |
| D-08 | ¿Se pueden desactivar unidades? | Sí, sin borrarlas, y una unidad inactiva no recibe cuotas |

## 11. Cambios respecto a la versión 0.1

- Se quitaron Docker Compose y Testcontainers (RNF-06); las pruebas de integración usan el PostgreSQL local.
- Se eliminó la capa de servicios: los controladores usan directamente los repositorios JPA y contienen las reglas de negocio.
- Se agregaron RNF-07 (política de contraseña, D-04) y RNF-08 (bloqueo por intentos fallidos, D-05), que antes eran solo decisiones pendientes.
- Se agregaron las reglas de negocio 9 a 12.
- La tabla `auditoria` guarda el correo de quien actuó (`usuario_correo`) en lugar de una llave a `usuario`, para poder registrar también intentos de personas sin sesión.
- La tabla `unidad` tiene el campo `activa` (D-08) y `usuario` los campos del bloqueo (D-05).
