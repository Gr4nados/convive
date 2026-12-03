# Especificación de Convive — Sprint 3

**Versión:** 0.2 (borrador para Puerta 1) · **Fecha:** 2 de diciembre de 2026
**Alcance:** HU-12 a HU-19 (mora automática, condonación, visitantes con QR, paquetes, PQRS, auditoría y reporte de cartera, y desbloqueo de cuentas), aviso de cuenta bloqueada en el inicio de sesión, ajustes de diseño (sección 9) y entrega final
**Estado:** pendiente de aprobación del PO (Julián Barney Jaimes Rincón)

Los requisitos usan la notación EARS (Mavin et al., 2009) y continúan la numeración del Sprint 2 (RF-13 a RF-25). Siguen vigentes los RNF-01 a RNF-16 de los sprints anteriores.

## 1. Contexto y alcance

Los sprints 1 y 2 dejaron usuarios, roles, unidades, zonas comunes, cuotas, pagos con recibo y reservas. Este sprint cierra el producto: la cartera calcula sola la mora y el Consejo controla su condonación; la portería controla visitantes y paquetes; los vecinos radican PQRS; y el Revisor fiscal puede auditar.

**Dentro del alcance:** interés de mora diario con tasa configurable, condonación aprobada por el Consejo, pases de visitante con código QR, registro de paquetes con aviso por correo, PQRS con estados, consulta de auditoría, reporte de cartera por antigüedad, desbloqueo de cuentas y restablecimiento de contraseña por el Administrador, aviso de cuenta bloqueada en el inicio de sesión, página de presentación pública y ajustes del diseño visual.

**Fuera del alcance:** cobro en línea, lectura del QR con la cámara del navegador (el lector de la portería escribe el código como un teclado), recuperación de contraseña por correo (el Administrador la restablece a mano, HU-19) y envío de correos con un proveedor real (ver D-26).

## 2. Actores y permisos nuevos

| Rol | Qué puede hacer en el Sprint 3 |
|---|---|
| Administrador | Configura la tasa de mora; responde las PQRS; desbloquea cuentas y restablece contraseñas |
| Contador | Ejecuta el cálculo de mora del día y consulta la cartera |
| Propietario / Residente | Autorizan visitantes (pase con QR) y radican y consultan sus PQRS |
| Vigilante | Verifica pases y registra el ingreso; registra paquetes y su entrega |
| Miembro del Consejo | Aprueba la condonación de intereses; consulta la cartera y las PQRS |
| Revisor fiscal | Consulta y filtra la auditoría y el reporte de cartera (solo lectura) |

> Lo que aquí no aparece, el rol no lo puede hacer. Los permisos se comprueban en el servidor (RNF-02).

## 3. Glosario

- **Interés de mora:** cobro adicional por cada día que una cuota sigue sin pagarse después de su vencimiento.
- **Condonación:** perdón de los intereses de mora pendientes de una unidad, aprobado por el Consejo (cambio CR-001).
- **Pase:** autorización de un visitante para una fecha y una unidad, con un código único representado en un QR.
- **PQRS:** petición, queja, reclamo o sugerencia de un propietario o residente.
- **Antigüedad:** días transcurridos desde el vencimiento de una cuota.

## 4. Historias y requisitos funcionales

### HU-12 · Mora automática
*Como Contador, quiero que el sistema calcule cada día el interés de mora de las cuotas vencidas, para no hacerlo a mano.* (Hace: Jhon · Valida: Lewing)

- **RF-26** Cuando comience cada día, el sistema calculará el interés de mora de cada cuota vencida con la tasa que haya configurado el Administrador.
- **RF-27** Si la tarea programada se ejecuta dos veces el mismo día, el sistema no repetirá el cálculo de ese día.
- **RF-28** Mientras una cuota esté pagada por completo, el sistema no le generará intereses.

### HU-13 · Condonación aprobada por el Consejo
*Como miembro del Consejo, quiero aprobar la condonación de intereses de mora, para que ninguna rebaja se haga sin autorización (CR-001).* (Hace: Jhon · Valida: Lewing)

- **RF-29** Cuando un miembro del Consejo apruebe la condonación de intereses de una unidad, el sistema pondrá en cero los intereses indicados y guardará quién la aprobó y el motivo.
- **RF-30** Si un usuario que no es del Consejo intenta condonar intereses, el sistema rechazará la acción y la registrará en la auditoría.

### HU-14 · Autorizar un visitante
*Como Residente, quiero autorizar a un visitante y generarle un pase con código QR, para agilizar su ingreso.* (Hace: Lewing · Valida: Jhon)

- **RF-31** Cuando un residente autorice a un visitante, el sistema generará un pase con código QR válido solo para la fecha y la unidad indicadas.
- **RF-32** Si la fecha de la visita es anterior a la fecha actual, el sistema rechazará la solicitud.

### HU-15 · Verificar el pase en portería
*Como Vigilante, quiero verificar el pase de un visitante y registrar su ingreso, para controlar quién entra al conjunto.* (Hace: Lewing · Valida: Jhon)

- **RF-33** Cuando el Vigilante lea un pase válido, el sistema registrará la hora de ingreso del visitante.
- **RF-34** Si el pase está vencido o ya fue usado, el sistema lo rechazará y mostrará el motivo.

### HU-16 · Paquetes
*Como Vigilante, quiero registrar los paquetes que llegan y avisar al residente por correo, para que no se acumulen en portería.* (Hace: Lewing · Valida: Jhon)

- **RF-35** Cuando el Vigilante registre un paquete para una unidad, el sistema enviará un correo a los residentes de esa unidad.
- **RF-36** Cuando el Vigilante marque un paquete como entregado, el sistema guardará la fecha, la hora y el nombre de quien lo recibió.

### HU-17 · PQRS
*Como Propietario o Residente, quiero radicar una PQRS y seguir su estado, para recibir respuesta de la administración.* (Hace: Lewing · Valida: Jhon)

- **RF-37** Cuando un propietario o un residente radique una PQRS, el sistema le asignará un número consecutivo y el estado RADICADA.
- **RF-38** Cuando el Administrador responda una PQRS, el sistema cambiará su estado a RESUELTA y avisará al solicitante por correo.

### HU-18 · Auditoría y reporte de cartera
*Como Revisor fiscal, quiero consultar la auditoría y el reporte de cartera, para verificar el manejo de las cuentas.* (Hace: Jhon · Valida: Lewing)

- **RF-39** Cuando el Revisor fiscal consulte la auditoría, el sistema le permitirá filtrar por usuario, fecha o acción, sin permitir editar ni borrar registros.
- **RF-40** Cuando el Revisor fiscal pida el reporte de cartera, el sistema agrupará lo adeudado por unidad y por antigüedad de la deuda (0 a 30 días, 31 a 60 días y más de 60 días).

### HU-19 · Desbloqueo de cuentas y restablecimiento de contraseña
*Como Administrador, quiero desbloquear una cuenta y restablecer la contraseña de un usuario, para que pueda volver a ingresar cuando se le bloquea o la olvida.* (Hace: Jhon · Valida: Lewing)

- **RF-41** Cuando el Administrador desbloquee una cuenta bloqueada por intentos fallidos, el sistema levantará el bloqueo, pondrá en cero los intentos y registrará la acción en la auditoría.
- **RF-42** Cuando el Administrador restablezca la contraseña de un usuario, el sistema guardará la nueva contraseña cifrada, levantará el bloqueo de la cuenta y registrará la acción en la auditoría.

## 5. Requisitos no funcionales (nuevos)

- **RNF-17** El sistema deberá calcular la mora con una restricción única en la base de datos (una fila por cuota y día), de modo que ni dos ejecuciones simultáneas dupliquen un interés.
- **RNF-18** Si el envío de un correo falla, el sistema no deshará el registro del paquete o de la PQRS: lo anotará en la auditoría y seguirá.
- **RNF-19** El sistema deberá generar el código de cada pase de forma aleatoria (UUID), de modo que no se pueda adivinar el de otro visitante.
- **RNF-20** El sistema no deberá ofrecer ninguna operación de edición ni de borrado sobre la auditoría.
- **RNF-21** Toda operación sensible de este sprint (condonación, cambio de tasa, ingreso de visitante, entrega de paquete, respuesta de PQRS) quedará en la auditoría con quién la hizo y cuándo.

## 6. Reglas de negocio

26. La tasa de mora es un porcentaje mensual mayor que 0 y hasta 10, configurada por el Administrador; la inicial es 2,00 % mensual (D-18).
27. El interés de un día es `saldo de la cuota × tasa / 100 / 30`, redondeado a dos decimales, mitad hacia arriba. Se calcula sobre el saldo de capital de la cuota, sin intereses sobre intereses (D-19).
28. Una cuota genera interés desde el día siguiente a su vencimiento y mientras su saldo sea mayor que 0. Hay como máximo un interés por cuota y por día.
29. El cálculo corre cada día a las 00:05 hora de Colombia. Si la aplicación estuvo apagada, al arrancar completa los días que faltan hasta hoy (D-20). El Contador también puede ejecutarlo a mano para el día de hoy; repetirlo no duplica nada.
30. Un pago se aplica primero a los intereses (regla 17 del Sprint 2), así que la mora pendiente se cobra antes que la cuota.
31. Condonar es poner en cero **todos** los intereses pendientes de una unidad; las cuotas no se condonan. Exige un motivo de al menos 10 caracteres y queda guardada con el valor perdonado, quién la aprobó y cuándo (D-21).
32. Un pase es para una unidad, una fecha y un visitante (nombre obligatorio). Solo se puede usar en su fecha y una vez (D-22). Lo autoriza una persona con vínculo activo con la unidad.
33. El Vigilante verifica el pase escribiendo su código (un lector de QR lo escribe como un teclado). Un código desconocido se rechaza (D-23).
34. Un paquete se registra para una unidad con una descripción. El aviso va a las personas con vínculo activo de tipo residente de esa unidad; si no hay ninguna, al propietario (D-24). Un paquete entregado no se puede volver a entregar.
35. Una PQRS tiene tipo (petición, queja, reclamo o sugerencia), asunto y descripción. El Administrador la responde una sola vez con un texto de respuesta; entonces queda RESUELTA y ya no se edita.
36. El Consejo y el Administrador consultan todas las PQRS; cada propietario o residente solo ve las suyas.
37. La auditoría solo se consulta. Los filtros son opcionales y se combinan.
38. En el reporte de cartera, la antigüedad de una cuota es hoy menos su fecha de vencimiento; una cuota no vencida cuenta en el tramo de 0 a 30 días. Los intereses pendientes se suman al tramo de su cuota (D-25).
39. Solo el Administrador desbloquea cuentas o restablece contraseñas. Desbloquear no cambia la contraseña; una cuenta que no está bloqueada no se desbloquea (D-27).
40. La contraseña restablecida cumple la misma política de D-04 (mínimo 8 caracteres, con letras y números). Nunca se guarda ni se registra en claro: la auditoría solo dice quién la restableció y a quién. El Administrador entrega la contraseña temporal por un medio seguro.
41. Cuando un ingreso falla y la cuenta del correo escrito está bloqueada (o queda bloqueada con ese mismo intento, el quinto seguido), el inicio de sesión muestra el aviso «Cuenta bloqueada», con la espera de 15 minutos y la opción de pedirle al Administrador que la desbloquee, en lugar del mensaje genérico de RF-02. En cualquier otro fallo se mantiene el mensaje genérico (D-28).

## 7. Modelo de datos preliminar

| Entidad | Campos principales |
|---|---|
| `parametro` | clave (única), valor (la tasa de mora usa la clave `tasa_mora_mensual`) |
| `interes_mora` (existente) | cuota_id, valor, saldo, causado_en; se agrega la restricción única (cuota_id, causado_en) |
| `condonacion` | id, unidad_id, valor, motivo, aprobada_por, fecha |
| `pase_visitante` | id, codigo (único), unidad_id, visitante, fecha_visita, creado_por, creado_en, ingreso_en |
| `paquete` | id, unidad_id, descripcion, registrado_por, recibido_en, entregado_en, recibido_por_nombre |
| `pqrs` | id, numero (secuencia, único), tipo, asunto, descripcion, estado, usuario_id, creada_en, respuesta, respondida_por, respondida_en |

Código nuevo en los paquetes `cartera` (mora, condonación, reporte), `porteria` (pases y paquetes), `pqrs`, y `auditoria` (consulta). Sin capa de servicios, como fija la constitución.

## 8. Dependencias y librerías

- **ZXing** (`com.google.zxing:core` y `javase`), para generar el QR del pase.
- **Spring Mail** (`spring-boot-starter-mail`), para los avisos por correo. Sin servidor SMTP configurado, los correos se escriben en el registro de la aplicación (D-26).
- **Spring Scheduling** (`@Scheduled`) para la tarea diaria de mora.
- `java.time` con el `Clock` inyectado, como en el Sprint 2.

## 9. Datos de demostración

El perfil `demo` se amplía con: un pase de visitante para hoy, un paquete sin entregar y dos PQRS (una radicada y una resuelta). Los intereses de la cuota vencida de la 1-101 los crea la propia aplicación al arrancar (D-20). Así se puede probar cada pantalla sin preparar datos.

## 9b. Diseño de la interfaz (ajustes)

Este sprint conserva la identidad del Sprint 2 (sección 9 de su especificación) con estos cambios, sin tocar ninguna regla de negocio:

- **Tipografía:** Plus Jakarta Sans, con Inter y la del sistema como respaldo (reemplaza a Inter como tipografía principal de D-17; se sigue cargando desde un CDN).
- **Barra superior fija** con la marca, el nombre y el rol del usuario y el botón de salir, además del menú lateral por rol.
- **Página de presentación pública** en la raíz (`/`): sin sesión muestra qué es Convive y el botón para ingresar; con sesión lleva al inicio del rol. No expone datos del conjunto.
- **Inicio de sesión:** además del mensaje genérico, el aviso de cuenta bloqueada (regla 41).

## 10. Decisiones pendientes del PO

Cada una trae la opción que usaremos si el PO no indica otra. Continúan las de los sprints 1 y 2 (D-01 a D-17).

| ID | Pregunta | Opción propuesta |
|---|---|---|
| D-18 | ¿Qué tasa de mora se usa? | La configura el Administrador, en % mensual (inicial 2,00 %), con tope de 10 % |
| D-19 | ¿Cómo se calcula el interés? | Simple y diario: saldo de la cuota × tasa / 100 / 30; sin interés sobre interés |
| D-20 | ¿Qué pasa si la aplicación estuvo apagada? | Al arrancar completa los días que faltan, un interés por día |
| D-21 | ¿Qué se condona? | Todos los intereses pendientes de la unidad, con motivo y aprobación guardados |
| D-22 | ¿Cuántas veces y cuándo se usa un pase? | Una vez, solo en la fecha de la visita |
| D-23 | ¿Cómo se lee el QR en portería? | El lector escribe el código en un campo de texto; no se usa la cámara |
| D-24 | ¿A quién se avisa de un paquete? | A los residentes activos de la unidad; si no hay, al propietario |
| D-25 | ¿Cómo se agrupa la antigüedad? | Por días desde el vencimiento de la cuota, con los intereses en el tramo de su cuota |
| D-26 | ¿Cómo se envían los correos sin servidor SMTP? | Se escriben en el registro de la aplicación; con SMTP configurado se envían de verdad |
| D-27 | ¿Cómo recupera el acceso quien olvida o bloquea su contraseña? | El Administrador desbloquea la cuenta o le asigna una contraseña temporal; no hay recuperación por correo |
| D-28 | ¿El inicio de sesión dice que la cuenta está bloqueada? | Sí: es la única excepción al mensaje genérico de RF-02. Solo aparece después de 5 intentos fallidos seguidos, así que no permite averiguar qué correos existen con un intento suelto |

## 11. Cambios respecto al plan de trabajo

- Las reglas de negocio 26 a 40 y las decisiones D-18 a D-27 son nuevas; el plan solo traía las historias HU-12 a HU-18 y los requisitos RF-26 a RF-40.
- Se agrega la HU-19 (RF-41 y RF-42), pedida por el PO durante el Sprint 3: el Administrador desbloquea cuentas y restablece contraseñas.
- Se agregan RNF-17 a RNF-21.
- Se agrega la regla 41 y la decisión D-28: el inicio de sesión avisa cuando la cuenta está bloqueada (excepción acotada a RF-02).
- Se agrega la sección 9b con los ajustes de diseño del sprint (tipografía Plus Jakarta Sans, barra superior y página de presentación).
- La versión publicada en línea se despliega en Render con un contenedor Docker (ver `docs/adr-001-despliegue-render.md`); el desarrollo y las pruebas siguen sin Docker.
- Los criterios de aceptación se descartaron: el proyecto no los incluye.
