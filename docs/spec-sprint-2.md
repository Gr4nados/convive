# Especificación de Convive — Sprint 2

**Versión:** 0.1 (borrador para Puerta 1) · **Fecha:** 25 de noviembre de 2026
**Alcance:** HU-07 a HU-11 (cuotas, pagos con recibo en PDF, estado de cuenta, reservas de zonas comunes con comprobante) y el rediseño visual de la aplicación (sección 9)
**Estado:** pendiente de aprobación del PO (Julián Barney Jaimes Rincón)

Los requisitos usan la notación EARS (Mavin et al., 2009) y continúan la numeración del Sprint 1 (RF-01 a RF-12). Los criterios de aceptación se descartaron (ver sección 11).

## 1. Contexto y alcance

El Sprint 1 dejó usuarios, roles, unidades con coeficiente, vínculos y zonas comunes. Este sprint construye sobre eso la cartera y las reservas: el Contador genera las cuotas del mes y registra pagos que producen un recibo en PDF; el Propietario consulta su estado de cuenta; el Residente reserva y cancela zonas comunes con su comprobante.

**Dentro del alcance:** rediseño de la interfaz (sección 9), generación de cuotas ordinarias por mes, registro de pagos con aplicación a intereses y cuotas, recibos en PDF, estado de cuenta del propietario, reservas con validaciones, comprobantes de reserva y de cancelación en PDF.

**Fuera del alcance (Sprint 3):** cálculo diario del interés de mora, condonación de intereses, visitantes, paquetes, PQRS y reportes del Revisor fiscal. Este sprint deja lista la estructura de intereses (tabla y orden de aplicación del pago), pero todavía no los genera.

## 2. Actores y permisos nuevos

| Rol | Qué puede hacer en el Sprint 2 |
|---|---|
| Contador | Genera cuotas del mes; registra pagos; consulta cuotas, pagos y descarga cualquier recibo |
| Propietario | Ve su estado de cuenta y descarga los recibos de sus unidades; también reserva y cancela (regla D-01: es superconjunto de Residente) |
| Residente | Reserva y cancela zonas comunes de sus unidades; descarga sus comprobantes |
| Administrador, Vigilante, Consejo, Revisor fiscal | Sin opciones nuevas en este sprint |

> Lo que aquí no aparece, el rol no lo puede hacer. Los permisos se comprueban en el servidor (RNF-02).

## 3. Glosario

- **Cuota ordinaria:** cobro mensual de administración de una unidad.
- **Presupuesto mensual:** valor total que el conjunto necesita recaudar en el mes; lo escribe el Contador al generar las cuotas.
- **Cuota vencida:** cuota con saldo mayor que 0 cuya fecha de vencimiento ya pasó.
- **Recibo:** constancia en PDF de un pago, con número consecutivo único.
- **Comprobante:** constancia en PDF de una reserva o de una cancelación, con su código.

## 4. Historias y requisitos funcionales

### HU-07 · Generar las cuotas del mes
*Como Contador, quiero generar las cuotas de administración de cada mes según el coeficiente, para cobrar a cada unidad lo que le corresponde.* (Hace: Jhon · Valida: Lewing)

- **RF-13** Cuando el Contador genere las cuotas de un mes, el sistema calculará la de cada unidad multiplicando el presupuesto mensual por su coeficiente de copropiedad.
- **RF-14** Si ya existen cuotas ordinarias de ese mes, el sistema rechazará una segunda generación para evitar duplicados.

### HU-08 · Registrar pagos y obtener el recibo
*Como Contador, quiero registrar el pago de una cuota y obtener su recibo en PDF, para dejar constancia de cada pago.* (Hace: Jhon · Valida: Lewing)

- **RF-15** Cuando el Contador registre un pago, el sistema lo aplicará primero a los intereses de mora y después a la cuota vencida más antigua.
- **RF-16** Cuando se registre un pago, el sistema generará un recibo en PDF con número consecutivo único, fecha y hora del pago y saldo restante.
- **RF-17** Si el valor del pago es cero o negativo, el sistema lo rechazará.

### HU-09 · Estado de cuenta del propietario
*Como Propietario, quiero ver mi estado de cuenta y descargar mis recibos, para saber cuánto debo y comprobar lo que he pagado.* (Hace: Jhon · Valida: Lewing)

- **RF-18** Cuando un propietario consulte su estado de cuenta, el sistema le mostrará solo las cuotas, los intereses, los pagos y el saldo de sus propias unidades.
- **RF-19** Cuando un propietario pida un recibo, el sistema le permitirá descargar en PDF únicamente los recibos de sus unidades.

### HU-10 · Reservar una zona común
*Como Residente, quiero reservar una zona común en un horario libre, para usarla sin cruces con otros vecinos.* (Hace: Lewing · Valida: Jhon)

- **RF-20** Cuando un residente solicite una reserva, el sistema la confirmará si la zona está libre en ese horario, dentro del horario de uso y dentro de la duración máxima.
- **RF-21** Si el horario pedido se cruza con otra reserva confirmada, el sistema rechazará la solicitud y mostrará los horarios libres de ese día.
- **RF-22** Si la unidad del residente tiene cuotas vencidas, el sistema rechazará la reserva e indicará el motivo.
- **RF-23** Cuando se confirme una reserva, el sistema generará un comprobante en PDF con su código, zona, fecha y horario.

### HU-11 · Cancelar una reserva
*Como Residente, quiero cancelar una reserva y recibir su comprobante, para liberar el horario cuando no lo voy a usar.* (Hace: Lewing · Valida: Jhon)

- **RF-24** Cuando un residente cancele una reserva con la anticipación mínima definida, el sistema liberará el horario y generará un comprobante de cancelación en PDF.
- **RF-25** Si falta menos que la anticipación mínima, el sistema rechazará la cancelación e indicará el motivo.

## 5. Requisitos no funcionales (nuevos)

- **RNF-09** El sistema deberá guardar los valores de dinero con dos decimales exactos (`NUMERIC(14,2)` en la base de datos y `BigDecimal` en el código), nunca con `double`.
- **RNF-10** El sistema deberá asignar el número de recibo con una secuencia de la base de datos, de modo que dos pagos simultáneos nunca reciban el mismo número.
- **RNF-11** Cuando el Contador genere cuotas o registre un pago, el sistema registrará en la auditoría quién lo hizo, cuándo y sobre qué unidad o mes.
- **RNF-12** El sistema deberá aplicar cada pago y generar cada reserva en una sola transacción: o se guardan todos sus cambios o ninguno.
- **RNF-13** El sistema deberá presentar todas sus pantallas con una misma identidad visual: paleta, tipografía, menú lateral y componentes comunes (tarjetas, tablas, insignias de estado y formularios).
- **RNF-14** El sistema deberá poder usarse desde una pantalla de 360 píxeles de ancho; en pantallas pequeñas el menú lateral se convierte en un menú desplegable.
- **RNF-15** El sistema deberá cuidar la accesibilidad: texto con contraste de al menos 4,5 a 1, una etiqueta en cada campo de formulario, estados que no dependan solo del color (cada insignia lleva texto) y foco visible al navegar con el teclado.
- **RNF-16** Cuando una acción termine, el sistema mostrará un mensaje de éxito o de error; cuando una lista esté vacía, dirá qué hacer. Los valores se muestran con el formato de Colombia: pesos como `$ 1.234.567,00`, fechas como `dd/MM/yyyy` y horas de 24 horas.

Siguen vigentes RNF-01 a RNF-08 del Sprint 1.

## 6. Reglas de negocio

13. El presupuesto mensual es mayor que 0. La cuota de una unidad es `presupuesto × coeficiente / 100`, redondeada a pesos enteros (mitad hacia arriba). Como los redondeos pueden hacer que la suma difiera en unos pesos del presupuesto, el sistema no ajusta ninguna cuota para cuadrarla (D-09).
14. Solo reciben cuota las unidades activas con al menos un propietario activo (regla 6 y RF-10 del Sprint 1). Las demás se omiten y el sistema le informa al Contador cuáles fueron.
15. Hay una sola generación de cuotas ordinarias por mes. Cada cuota vence el día 10 del mes al que corresponde (D-10).
16. Una cuota queda *pagada* cuando su saldo llega a 0. Un pago puede cubrir parte de una cuota.
17. Un pago se aplica en este orden: intereses de mora pendientes (de la más antigua a la más reciente) y luego cuotas pendientes, de la más antigua a la más reciente (D-11). Si el pago supera todo lo que la unidad debe, el sistema lo rechaza e informa cuánto debe (D-12).
18. Los pagos y los recibos no se editan ni se borran.
19. Una cuota está *vencida* cuando su saldo es mayor que 0 y hoy es posterior a su fecha de vencimiento.
20. Una reserva tiene una zona, una unidad, una fecha futura, una hora de inicio y una hora de fin. La zona se reserva completa: no hay dos reservas confirmadas que se crucen en la misma zona y fecha. Dos reservas que se tocan en un extremo (una termina a las 10:00 y otra empieza a las 10:00) no se cruzan (D-13).
21. La reserva debe quedar dentro del horario de uso de la zona, y su duración no puede superar la duración máxima de la zona.
22. Si la zona tiene tarifa, su valor queda copiado en la reserva en el momento de reservar; si la tarifa cambia después, la reserva conserva el valor original. En este sprint no se cobra: el valor solo aparece en el comprobante (D-14).
23. El residente reserva a nombre de una de sus unidades (donde tiene un vínculo activo). Si tiene varias, elige cuál.
24. Una reserva se puede cancelar mientras falten 24 horas o más para su inicio (D-15). Una reserva cancelada libera el horario y no se puede reactivar.
25. Todo comprobante y todo recibo se regenera a partir de los datos guardados, así que siempre muestra lo mismo.

## 7. Modelo de datos preliminar

| Entidad | Campos principales |
|---|---|
| `generacion_cuotas` | id, periodo (primer día del mes, único), presupuesto, generada_por, generada_en |
| `cuota` | id, generacion_id, unidad_id, periodo, valor, saldo, vence |
| `interes_mora` | id, cuota_id, valor, saldo, causado_en (se llena desde el Sprint 3) |
| `pago` | id, unidad_id, valor, fecha, registrado_por, recibo_numero (secuencia, único) |
| `aplicacion_pago` | id, pago_id, cuota_id o interes_id, valor |
| `reserva` | id, zona_id, unidad_id, usuario_id, fecha, hora_inicio, hora_fin, tarifa, estado (CONFIRMADA o CANCELADA), codigo (único), creada_en, cancelada_en |

Se refinará en el plan técnico (Puerta 2). Estructura de código: nuevo paquete `cartera` (cuotas y pagos) y las reservas dentro de `convivencia`, sin capa de servicios (controlador y repositorio), como fija la constitución.

## 8. Dependencias y librerías

- **OpenPDF**, para generar los recibos y comprobantes en PDF (ya permitida por la constitución, sección 3). Es una dependencia nueva en el `pom.xml`.
- `java.time` con el `Clock` inyectado para todo cálculo de fechas, incluida la antelación de cancelación y las cuotas vencidas.

## 9. Diseño de la interfaz

El Sprint 1 entregó pantallas funcionales con el aspecto por defecto de Bootstrap. Este sprint les da una identidad propia para que el sistema se vea como un producto y no como un formulario básico. No cambia ninguna regla de negocio.

**Identidad visual**

| Elemento | Decisión |
|---|---|
| Color principal | Índigo `#4F46E5` para botones, enlaces y la opción activa del menú |
| Menú y cabecera | Barra lateral oscura (`#0F172A`) con ícono y texto por opción; la opción activa se resalta |
| Fondo y tarjetas | Fondo gris muy claro (`#F4F6FB`), tarjetas blancas con bordes redondeados y sombra suave |
| Estados | Insignias con punto y texto: verde (activo, pagada), ámbar (pendiente, sin propietario), rojo (vencida, cancelada) y gris (inactivo) |
| Tipografía | Inter (con la del sistema como respaldo), títulos en peso 600 |
| Íconos | Bootstrap Icons |

**Pantallas rediseñadas**

- **Inicio de sesión:** pantalla dividida, con el panel de marca y sus beneficios a un lado y el formulario al otro (RF-01, RF-02 no cambian).
- **Inicio:** saludo con la fecha y tarjetas de resumen según el rol (por ejemplo, para el Contador la cartera pendiente y las cuotas vencidas; para el Propietario su saldo y sus próximas reservas), seguidas de los accesos a sus opciones.
- **Listas, formularios y detalle:** encabezado de página con título, descripción corta y botón de acción principal; tablas con insignias de estado; mensajes de lista vacía que dicen qué hacer.
- **Pantallas nuevas del sprint:** cuotas, pagos, estado de cuenta y reservas se construyen directamente con estos componentes.
- **Páginas de error y de acceso denegado:** con el mismo estilo y un botón para volver al inicio.

**Cómo se construye:** las plantillas Thymeleaf comparten un único fragmento de diseño (cabecera, menú lateral y mensajes) y una hoja de estilos propia (`convive.css`). Bootstrap, Bootstrap Icons y la tipografía Inter se cargan desde un CDN, igual que Bootstrap en el Sprint 1; no se agrega ninguna dependencia al `pom.xml` por el diseño. Cada rol sigue viendo solo su menú (RF-05).

## 10. Datos de demostración

El perfil `demo` se amplía con: la cuota del mes pasado de la unidad 1-101, ya vencida y con un pago parcial de $ 50.000 (con su recibo); el propietario también queda vinculado a la unidad 1-102, que no debe nada; y una reserva confirmada de la 1-102 en la Zona BBQ dentro de diez días. Con eso se pueden probar el estado de cuenta, el rechazo por cuotas vencidas, los cruces de horario y la cancelación.

## 11. Criterios de aceptación

**Descartados.** El proyecto no incluye criterios de aceptación; cada requisito EARS se verifica con sus pruebas automáticas (JUnit).

## 12. Decisiones pendientes del PO

Cada una trae la opción que usaremos si el PO no indica otra. Continúan las del Sprint 1 (D-01 a D-08).

| ID | Pregunta | Opción propuesta |
|---|---|---|
| D-09 | ¿Cómo se redondea la cuota de cada unidad? | A pesos enteros, mitad hacia arriba, sin ajustar para cuadrar el total |
| D-10 | ¿Qué día vence la cuota? | El día 10 del mes al que corresponde |
| D-11 | ¿En qué orden se aplica un pago? | Intereses primero y luego las cuotas de la más antigua a la más reciente, estén vencidas o no |
| D-12 | ¿Se aceptan pagos mayores que la deuda (saldo a favor)? | No: se rechazan e informan cuánto debe la unidad |
| D-13 | ¿Una zona se reserva completa o por cupos según su aforo? | Completa: una sola reserva por horario; el aforo es informativo |
| D-14 | ¿La tarifa de una zona se cobra al reservar? | No en este sprint: se copia a la reserva y aparece en el comprobante |
| D-15 | ¿Con cuánta anticipación mínima se puede cancelar? | 24 horas antes del inicio de la reserva |
| D-16 | ¿Hay un tope de reservas por unidad? | No en este sprint |
| D-17 | ¿Se aceptan Bootstrap Icons y la tipografía Inter desde un CDN para el diseño? | Sí, igual que Bootstrap; no se agrega ninguna dependencia al `pom.xml` |

## 13. Cambios respecto al plan de trabajo

- Las reglas de negocio 13 a 25 y las decisiones D-09 a D-16 son nuevas; el plan solo traía las historias y los requisitos RF-13 a RF-25.
- Se agregan RNF-09 a RNF-16 (los cuatro últimos son de diseño: RNF-13 a RNF-16); continúan los RNF-01 a RNF-08 del Sprint 1.
- Se agrega la sección 9 con el diseño de la interfaz, que el plan de trabajo no traía en ningún sprint.
- Las fechas del Sprint 2 en el plan (19 al 26 de noviembre) se mantienen; el trabajo empezó el 25 de noviembre.
