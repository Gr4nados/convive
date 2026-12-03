# Convive · Manual de usuario

Convive administra un conjunto residencial: unidades, cuotas y pagos, reservas de zonas comunes, portería, PQRS y
auditoría. Cada persona entra con su correo y su contraseña, y ve en el menú **solo las opciones de su rol**.

Todos los datos de la versión de demostración son ficticios.

## 1. Ingresar al sistema

1. Abre la dirección de Convive. Sin sesión verás la página de presentación; pulsa **Ingresar**.
2. Escribe tu correo y tu contraseña.
3. Si algo está mal, verás *"Correo o contraseña incorrectos"*; el sistema no dice cuál de los dos falló.
4. Después de **5 intentos fallidos seguidos**, la cuenta se bloquea 15 minutos y aparece el aviso **"Cuenta bloqueada"**.
   Espera o pídele al Administrador que la desbloquee.
5. Para salir, usa **Cerrar sesión** en la barra superior.

### Usuarios de demostración

| Correo | Rol | Contraseña |
|---|---|---|
| admin@convive.test | Administrador | Admin1234 |
| contador@convive.test | Contador | Demo1234 |
| propietario@convive.test | Propietario | Demo1234 |
| residente@convive.test | Residente | Demo1234 |
| vigilante@convive.test | Vigilante | Demo1234 |
| consejo@convive.test | Miembro del Consejo | Demo1234 |
| revisor@convive.test | Revisor fiscal | Demo1234 |

## 2. Pantalla de inicio y navegación

- **Barra superior:** marca de Convive, tu nombre, tu rol y el botón **Cerrar sesión**.
- **Menú lateral:** las opciones de tu rol. En el celular se convierte en un menú desplegable.
- **Inicio:** saludo con la fecha y accesos a tus opciones. El Contador ve además el saldo total de la cartera y las cuotas vencidas.
- Cada acción termina con un mensaje verde (éxito) o rojo (error). Los valores se muestran en pesos colombianos
  (`$ 1.234.567,00`), las fechas como `dd/MM/aaaa` y las horas en formato de 24 horas.
- Si intentas abrir una página que tu rol no permite, verás **Acceso denegado** y el intento queda registrado.

## 3. Administrador

| Opción | Qué puedes hacer |
|---|---|
| **Usuarios** | Crear usuarios con uno de los 7 roles; editar nombre, correo y rol; desactivar o activar cuentas. No puedes desactivar tu propia cuenta ni cambiar tu propio rol |
| | **Desbloquear** una cuenta bloqueada por intentos fallidos (no cambia su contraseña) |
| | **Contraseña:** asignar una contraseña temporal (mínimo 8 caracteres con letras y números). Entrégasela a la persona por un medio seguro |
| **Unidades** | Registrar unidades con torre, número y coeficiente (la suma de todos no puede pasar de 100 %); desactivarlas; asociar propietarios y residentes con su fecha de inicio y terminar un vínculo |
| **Zonas comunes** | Registrar zonas con horario de apertura y cierre, aforo, duración máxima de reserva y tarifa opcional |
| **Tasa de mora** | Cambiar la tasa de mora mensual (más de 0 y hasta 10 %; la inicial es 2 %) |
| **Gestión de PQRS** | Ver todas las PQRS y responder las radicadas. Al responder, queda RESUELTA y se avisa al solicitante por correo |

Reglas útiles:
- Para ser **propietario** de una unidad, la persona debe tener el rol Propietario; para ser **residente**, Propietario o Residente.
- Una unidad sin propietario activo no recibe cuotas.

## 4. Contador

| Opción | Qué puedes hacer |
|---|---|
| **Cuotas** | Generar las cuotas de un mes escribiendo el mes y el presupuesto. Cada unidad paga `presupuesto × coeficiente / 100`, redondeado a pesos. Las cuotas vencen el día 10. Un mes solo se genera una vez; el sistema avisa qué unidades se omitieron (inactivas o sin propietario) |
| **Pagos** | Registrar un pago de una unidad. Se aplica primero a los intereses de mora y luego a las cuotas más antiguas. No se aceptan pagos en cero ni mayores que la deuda. Cada pago genera un **recibo en PDF** con número consecutivo |
| **Mora** | Ver los intereses pendientes por unidad. **Calcular mora de hoy** ejecuta el cálculo a mano; repetirlo no duplica nada |
| **Cartera** | Reporte de lo adeudado por unidad en tramos de 0-30, 31-60 y más de 60 días |
| **Unidades** | Consulta (solo lectura) |

La mora se calcula sola cada noche a las 00:05: `saldo de la cuota × tasa / 100 / 30` por cada día de atraso.

## 5. Propietario

| Opción | Qué puedes hacer |
|---|---|
| **Mis unidades** | Ver las unidades con las que tienes un vínculo activo |
| **Estado de cuenta** | Ver cuotas, intereses, pagos y saldo de tus unidades, y descargar tus recibos en PDF |
| **Reservas**, **Visitantes**, **PQRS** | Lo mismo que el Residente (sección 6) |

## 6. Residente

| Opción | Qué puedes hacer |
|---|---|
| **Mis unidades** | Ver las unidades donde vives |
| **Reservas** | Reservar una zona común para una de tus unidades: fecha futura, dentro del horario de la zona y sin pasar la duración máxima. Si el horario se cruza con otra reserva, el sistema muestra los horarios libres del día. Si la unidad tiene cuotas vencidas, la reserva se rechaza. Cada reserva tiene su **comprobante en PDF** |
| | **Cancelar** una reserva con al menos 24 horas de anticipación; recibes el comprobante de cancelación |
| **Visitantes** | Autorizar a un visitante (nombre, unidad y fecha de hoy o futura). El sistema genera un **pase con código QR**, válido solo ese día y una vez |
| **PQRS** | Radicar una petición, queja, reclamo o sugerencia (tipo, asunto y descripción). Recibe un número consecutivo y el estado RADICADA. Aquí ves solo las tuyas y la respuesta cuando llegue |

## 7. Vigilante

| Opción | Qué puedes hacer |
|---|---|
| **Portería** | Escribir (o leer con el lector de QR) el código del pase y registrar el ingreso. Se rechazan los pases de otro día, los ya usados y los códigos desconocidos, con el motivo |
| **Paquetes** | Registrar un paquete para una unidad con una descripción: se avisa por correo a sus residentes (o al propietario si no hay residentes). Marcarlo como **entregado** escribiendo el nombre de quien lo recibe; un paquete entregado no se entrega de nuevo |
| **Unidades** | Consulta (solo lectura) |

## 8. Miembro del Consejo

| Opción | Qué puedes hacer |
|---|---|
| **Condonaciones** | Perdonar **todos** los intereses de mora pendientes de una unidad, con un motivo de al menos 10 caracteres. Las cuotas no se condonan. Queda guardado quién aprobó, cuándo y cuánto |
| **Cartera** | Reporte de cartera por antigüedad |
| **Gestión de PQRS** | Consultar todas las PQRS (no las responde) |
| **Unidades** | Consulta (solo lectura) |

## 9. Revisor fiscal

| Opción | Qué puedes hacer |
|---|---|
| **Auditoría** | Consultar la bitácora y filtrarla por usuario, acción y rango de fechas. No se puede editar ni borrar |
| **Cartera** | Reporte de cartera por antigüedad |
| **Unidades**, **Zonas comunes** | Consulta (solo lectura) |

## 10. Correos

Los avisos de paquetes y de respuestas de PQRS se envían por correo cuando hay un servidor SMTP configurado. En la versión
de demostración (local y en línea) no lo hay: los avisos se escriben en el registro de la aplicación como
**"Correo simulado"**.

## 11. Preguntas frecuentes

| Pregunta | Respuesta |
|---|---|
| Olvidé mi contraseña | No hay recuperación por correo. Pídele al Administrador una contraseña temporal |
| Mi cuenta dice "Cuenta bloqueada" | Espera 15 minutos o pide al Administrador que la desbloquee |
| No veo una opción del menú | Tu rol no la tiene; el sistema también la rechaza si escribes la dirección a mano |
| Mi reserva fue rechazada por mora | La unidad tiene cuotas vencidas: el Contador debe registrar el pago primero |
| El pase del visitante no funciona | Solo sirve el día de la visita y una sola vez |
