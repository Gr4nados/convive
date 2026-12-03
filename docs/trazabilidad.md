# Convive · Matriz de trazabilidad

Cada requisito funcional (RF) con su historia (HU), dónde está implementado y cómo se verifica. Las pruebas están en
`src/test/java/com/convive/app/` (114 pruebas JUnit 5 + Mockito, todas en verde al 3 de diciembre de 2026). La columna
*Verificación* dice si el requisito tiene prueba automática (**Auto**), si la tiene solo en parte (**Parcial**) o si se
comprueba a mano con los datos demo y la guía del README (**Manual**).

Las tarjetas del tablero Kanban (columna *Tarea* del plan de trabajo) se llevan en el tablero del equipo, fuera del repositorio.

## Sprint 1 · Acceso, unidades y zonas comunes

| RF | HU | Implementación | Pruebas | Verificación |
|---|---|---|---|---|
| RF-01 | HU-01 | `SeguridadConfig`, `CargadorUsuarios` | `AccesoIntegracionTest.elAdministradorInicialPuedeIniciarSesion` | Auto |
| RF-02 | HU-01 | `ManejadorFalloLogin`, `login.html` | `AccesoIntegracionTest.unaContrasenaIncorrectaSeRechazaSinDecirQueDatoFallo` | Auto |
| RF-03 | HU-02 | `UsuarioController` | `UsuarioControllerTest.creaUsuarioConUnRolYContrasenaCifrada`, `rechazaUnCorreoRepetido` | Auto |
| RF-04 | HU-02 | `UsuarioController`, `UsuarioDetalle` | `AccesoIntegracionTest.unaCuentaDesactivadaNoPuedeIniciarSesion`; `UsuarioControllerTest.desactivaUnaCuentaYLoDejaEnLaAuditoria`, `nadiePuedeDesactivarSuPropiaCuenta` | Auto |
| RF-05 | HU-03 | `ReglasAcceso.menuPara` | `AccesoIntegracionTest.elMenuDependeDelRol`; `ReglasAccesoTest` (9 pruebas, una por rol) | Auto |
| RF-06 | HU-03 | `ManejadorAccesoDenegado` | `AccesoIntegracionTest.unaPaginaQueElRolNoPermiteSeRechazaYQuedaAuditada`, `sinSesionSeRedirigeAlLogin` | Auto |
| RF-07 | HU-04 | `UnidadController` | `UnidadControllerTest.registraLaUnidadConTorreNumeroYCoeficiente`, `rechazaUnaTorreYNumeroRepetidos` | Auto |
| RF-08 | HU-04 | `UnidadController` | `UnidadControllerTest.rechazaLaUnidadSiLaSumaSuperaElCienPorCiento`, `aceptaLaUnidadQueCompletaExactamenteElCienPorCiento`, `alEditarNoCuentaElCoeficienteDeLaMismaUnidad`; `UnidadesIntegracionTest.laSumaDeCoeficientesNuncaSuperaElCienPorCiento`, `alEditarUnaUnidadSuCoeficienteNoSeCuentaDosVeces` | Auto |
| RF-09 | HU-05 | `UnidadController` (vínculos) | `UnidadControllerTest.asociaUnPropietarioConSuFechaDeInicio`, `soloUnUsuarioConRolPropietarioPuedeSerPropietarioDeUnaUnidad`, `noAsociaCuentasDesactivadas`, `noRepiteUnVinculoActivoDeLaMismaPersonaConLaUnidad`, `finalizarUnVinculoLeFijaLaFechaDeHoy` | Auto |
| RF-10 | HU-05 | `UnidadController`, `CuotaController` | `UnidadControllerTest.elDetalleIndicaSiLaUnidadTienePropietarioActivo`; `UnidadesIntegracionTest.unaUnidadTienePropietarioActivoSoloDespuesDeAsociarlo`; `CarteraIntegracionTest.elMismoMesNoSeGeneraDosVecesYLaUnidadSinPropietarioSeOmite` | Auto |
| RF-11 | HU-06 | `ZonaComunController` | `ZonaComunControllerTest.guardaHorarioAforoYDuracionMaxima`, `laHoraDeCierreDebeSerPosteriorALaDeApertura`, `noPermiteDosZonasConElMismoNombre` | Auto |
| RF-12 | HU-06 | `ZonaComunController`, `ReservaController` | `ZonaComunControllerTest.guardaLaTarifaCuandoLaZonaLaTiene`, `laTarifaQuedaVaciaCuandoLaZonaNoTieneCosto`; `UnidadesIntegracionTest.laZonaComunGuardaSuTarifaOpcional`; `ReservaControllerTest.confirmaLaReservaYCopiaLaTarifa` | Auto |

## Sprint 2 · Cartera y reservas

| RF | HU | Implementación | Pruebas | Verificación |
|---|---|---|---|---|
| RF-13 | HU-07 | `CuotaController` | `CuotaControllerTest.calculaLaCuotaSegunElCoeficiente`, `redondeaAPesosEnterosMitadHaciaArriba` | Auto |
| RF-14 | HU-07 | `CuotaController`; restricción única `uk_generacion_periodo` | `CarteraIntegracionTest.elMismoMesNoSeGeneraDosVecesYLaUnidadSinPropietarioSeOmite` | Auto |
| RF-15 | HU-08 | `PagoController` | `PagoControllerTest.aplicaPrimeroInteresesYLuegoCuotasAntiguas`, `pagoParcialDejaLaCuotaConSaldo` | Auto |
| RF-16 | HU-08 | `PagoController`, `ReciboPdf`; secuencia `recibo_seq` | `CarteraIntegracionTest.cadaPagoGeneraUnReciboPdfConNumeroConsecutivoYSaldo` (lee el texto del PDF) | Auto |
| RF-17 | HU-08 | `PagoForm` (`@DecimalMin 0.01`), `PagoController` | `CarteraIntegracionTest.unPagoEnCeroONegativoSeRechaza`; `PagoControllerTest.rechazaPagoMayorQueLaDeuda`, `rechazaPagoSiLaUnidadNoDebeNada` | Auto |
| RF-18 | HU-09 | `EstadoCuentaController` | `CarteraIntegracionTest.elEstadoDeCuentaMuestraSoloLasUnidadesPropias`; `ReglasAccesoTest.soloElPropietarioVeElEstadoDeCuenta` | Auto |
| RF-19 | HU-09 | `EstadoCuentaController` (`/mi-cuenta/recibos/{id}`) | `CarteraIntegracionTest.elPropietarioSoloDescargaLosRecibosDeSusUnidades` | Auto |
| RF-20 | HU-10 | `ReservaController` | `ReservaControllerTest.confirmaLaReservaYCopiaLaTarifa`, `rechazaHorarioFueraDelUsoDeLaZona`, `rechazaDuracionMayorALaMaxima`, `rechazaReservaEnElPasado`, `noPermiteReservarParaUnaUnidadAjena` | Auto |
| RF-21 | HU-10 | `ReservaController` | `ReservaControllerTest.rechazaCruceConOtraReserva`, `calculaLosHorariosLibres` | Auto |
| RF-22 | HU-10 | `ReservaController`, `CuotaRepository` | `ReservaControllerTest.rechazaSiLaUnidadTieneCuotasVencidas`; `CuotaControllerTest.cuotaPagadaYVencida` | Auto |
| RF-23 | HU-10 | `ComprobantePdf` | `ReservaIntegracionTest.laReservaConfirmadaGeneraSuComprobantePdf` (lee el texto del PDF) | Auto |
| RF-24 | HU-11 | `ReservaController`, `ComprobantePdf` | `ReservaControllerTest.cancelaSoloConVeinticuatroHorasDeAnticipacion` | Auto |
| RF-25 | HU-11 | `ReservaController` | `ReservaControllerTest.cancelaSoloConVeinticuatroHorasDeAnticipacion` | Auto |

## Sprint 3 · Mora, portería, PQRS, auditoría y desbloqueo

| RF | HU | Implementación | Pruebas | Verificación |
|---|---|---|---|---|
| RF-26 | HU-12 | `MoraProceso` (`@Scheduled` 00:05) | `MoraProcesoTest.elInteresDiarioEsSaldoPorTasaEntreCienEntreTreinta`, `sinParametroUsaLaTasaInicial`, `usaLaTasaConfigurada`, `causaUnInteresPorDiaVencido`, `unaCuotaQueAunNoVenceNoGeneraInteres`, `elInteresSeCalculaSobreElSaldoDeLaCuota` | Auto |
| RF-27 | HU-12 | `MoraProceso`; restricción `uk_interes_cuota_dia` | `MoraProcesoTest.noRepiteDiasYaCausados` | Auto |
| RF-28 | HU-12 | `CuotaRepository.pendientes()` (solo cuotas con saldo > 0) | `CarteraIntegracionTest.unaCuotaPagadaNoGeneraIntereses` | Auto |
| RF-29 | HU-13 | `CondonacionController` | `CondonacionControllerTest.condonaPonenEnCeroTodosLosInteresesDeLaUnidad`, `noSePuedeCondonarUnaUnidadSinIntereses` | Auto |
| RF-30 | HU-13 | `ReglasAcceso` (`/condonaciones` solo Consejo), `ManejadorAccesoDenegado` | `CarteraIntegracionTest.quienNoEsDelConsejoNoPuedeCondonarYQuedaAuditado`; `Sprint3IntegracionTest.elConsejoVeCondonacionesYSoloConsultaLasPqrs` | Auto |
| RF-31 | HU-14 | `VisitanteController`, `QrGenerador` | `VisitanteIntegracionTest.autorizarUnVisitanteGeneraUnPaseConQrParaEsaFechaYUnidad` (decodifica el QR), `noSeAutorizaUnVisitanteParaUnaUnidadAjena`; `PorteriaControllerTest.elQrSeGeneraComoPng` | Auto |
| RF-32 | HU-14 | `VisitanteController` | `VisitanteIntegracionTest.unaFechaDeVisitaPasadaSeRechaza` | Auto |
| RF-33 | HU-15 | `PorteriaController` | `PorteriaControllerTest.unPaseDeHoyRegistraElIngreso` | Auto |
| RF-34 | HU-15 | `PorteriaController` | `PorteriaControllerTest.unPaseUsadoSeRechaza`, `unPaseDeOtroDiaSeRechaza`, `unPaseFuturoSeRechaza`, `unCodigoDesconocidoSeRechaza` | Auto |
| RF-35 | HU-16 | `PaqueteController`, `Notificador` | `PaqueteControllerTest.avisaALosResidentesActivos`, `sinResidentesAvisaAlPropietario` | Auto |
| RF-36 | HU-16 | `PaqueteController` | `PaqueteControllerTest.laEntregaGuardaQuienRecibe`, `laEntregaExigeElNombre`, `unPaqueteEntregadoNoSeEntregaDeNuevo` | Auto |
| RF-37 | HU-17 | `PqrsController`; secuencia `pqrs_seq` | `Sprint3IntegracionTest.elNumeroDePqrsEsConsecutivo`; `GestionPqrsControllerTest.elNumeroTieneCerosALaIzquierda` | Auto |
| RF-38 | HU-17 | `GestionPqrsController`, `Notificador` | `GestionPqrsControllerTest.responderLaDejaResueltaYAvisaAlSolicitante`, `noSeRespondeDosVeces`, `laRespuestaNoPuedeEstarVacia` | Auto |
| RF-39 | HU-18 | `AuditoriaController` | `Sprint3IntegracionTest.elRevisorConsultaLaAuditoriaConYSinFiltros` | Auto |
| RF-40 | HU-18 | `ReporteCarteraController` | `ReporteCarteraControllerTest.laAntiguedadSeCuentaEnDiasDesdeElVencimiento`, `unaCuotaQueNoHaVencidoCuentaCeroDias`, `lasFilasSeReparteEnLosTresTramos`; `Sprint3IntegracionTest.elContadorVeLaMoraYLaCartera` | Auto |
| RF-41 | HU-19 | `UsuarioController.desbloquear` | `UsuarioControllerTest.desbloquearLevantaElBloqueoYAudita`, `desbloquearUnaCuentaLibreNoHaceNada` | Auto |
| RF-42 | HU-19 | `UsuarioController` (contraseña temporal) | `UsuarioControllerTest.restablecerGuardaLaContrasenaCifradaYLevantaElBloqueo`, `restablecerRechazaUnaContrasenaDebil`; `Sprint3IntegracionTest.elAdministradorRestableceContrasenas` | Auto |
| Regla 41 / D-28 | HU-01, HU-19 | `ManejadorFalloLogin`, `login.html` (aviso "Cuenta bloqueada") | `AccesoIntegracionTest.cincoFallosBloqueanElIngresoAunConLaContrasenaCorrecta` (redirige a `/login?bloqueado`) | Auto |

## Requisitos no funcionales

| RNF | Qué exige | Cómo se cumple | Verificación |
|---|---|---|---|
| RNF-01 | Contraseñas con BCrypt | `SeguridadConfig` (`PasswordEncoder`) | Auto: `UsuarioControllerTest.creaUsuarioConUnRolYContrasenaCifrada` |
| RNF-02 | Permisos en el servidor | `ReglasAcceso.REGLAS` aplicadas por Spring Security | Auto: `AccesoIntegracionTest`, `Sprint3IntegracionTest` |
| RNF-03 | Fecha y hora desde `Clock` (Bogotá) | `ClockConfig`; las pruebas usan relojes fijos | Auto (pruebas con `Clock.fixed`) |
| RNF-04 | CSRF en formularios | Activo por defecto en Spring Security | Auto: `Sprint3IntegracionTest` envía el token con `csrf()` |
| RNF-05 | Auditoría de cambios de usuarios | `UsuarioController` + `RegistroAuditoria` | Auto: `AccesoIntegracionTest.crearUnUsuarioQuedaEnLaAuditoria` |
| RNF-06 | Esquema desde una base vacía | Flyway V1–V7 (+ V100–V102 con `demo`) | Auto: `ConviveApplicationTests`; manual el 2-dic-2026 sobre una base vacía, local y con variables de entorno |
| RNF-07 | Contraseña de 8+ caracteres con letras y números | `PoliticaAcceso` | Auto: `UsuarioControllerTest.exigeContrasenaDeAlMenosOchoCaracteresConLetrasYNumeros` |
| RNF-08 | Bloqueo tras 5 fallos por 15 minutos | `ControlIntentos` | Auto: `ControlIntentosTest` (2), `AccesoIntegracionTest.cincoFallosBloquean…` |
| RNF-09 | Dinero con `BigDecimal` y `NUMERIC(14,2)` | Entidades y migraciones V5–V7 | Revisión de código |
| RNF-10 | Número de recibo por secuencia | `recibo_seq` (y `reserva_seq`, `pqrs_seq`) | Auto: `CarteraIntegracionTest.cadaPagoGeneraUnReciboPdfConNumeroConsecutivoYSaldo`; `Sprint3IntegracionTest.elNumeroDePqrsEsConsecutivo` |
| RNF-11 | Auditoría de cuotas y pagos | `CuotaController`, `PagoController` | Manual (bitácora en `/auditoria`) |
| RNF-12 | Pago y reserva en una sola transacción | `@Transactional` en los controladores | Revisión de código |
| RNF-13 – RNF-16 | Diseño, 360 px, accesibilidad y mensajes | `layout.html`, `convive.css`, `Formato` | Manual |
| RNF-17 | Mora sin duplicados | Restricción `uk_interes_cuota_dia` | Auto: `MoraProcesoTest.noRepiteDiasYaCausados` |
| RNF-18 | Un correo fallido no deshace el registro | `Notificador` (captura el error y audita) | Revisión de código |
| RNF-19 | Código de pase aleatorio | `UUID.randomUUID()` en `VisitanteController` | Auto: `VisitanteIntegracionTest.autorizarUnVisitanteGeneraUnPaseConQrParaEsaFechaYUnidad` |
| RNF-20 | Auditoría sin edición ni borrado | `AuditoriaController` solo tiene consulta | Revisión de código |
| RNF-21 | Operaciones sensibles del Sprint 3 auditadas | Controladores de cartera, portería y PQRS | Manual (bitácora en `/auditoria`) |

## Resumen

| | RF con prueba automática | Parcial | Solo manual |
|---|---|---|---|
| Sprint 1 (RF-01 a RF-12) | 12 | 0 | 0 |
| Sprint 2 (RF-13 a RF-25) | 13 | 0 | 0 |
| Sprint 3 (RF-26 a RF-42) | 17 | 0 | 0 |
| **Total (42)** | **42** | **0** | **0** |

Los 42 requisitos funcionales tienen al menos una prueba automática. Las 11 pruebas de integración agregadas el 3 de
diciembre de 2026 (`CarteraIntegracionTest`, `ReservaIntegracionTest` y `VisitanteIntegracionTest`) corren contra
`convive_test` y revisan también el contenido de los PDF y del código QR. Los RNF de diseño y accesibilidad
(RNF-13 a RNF-16) y algunos de auditoría siguen verificándose a mano o por revisión de código.
