# CdU6 · Notificar cita: diseño de las pruebas

Requisito: RF-2. El personal administrativo inicia el aviso al paciente al reprogramar una cita mediante el CdU26. El CdU6 reutiliza el servicio genérico de notificaciones del CdU5. Referencias: issues [#158](https://github.com/CarlosMartinezCerro/ISO26-ISO2-3B2.03/issues/158), [#159](https://github.com/CarlosMartinezCerro/ISO26-ISO2-3B2.03/issues/159) y [#160](https://github.com/CarlosMartinezCerro/ISO26-ISO2-3B2.03/issues/160).

Metodología: técnicas de T.4 (clases de equivalencia, each use, pairwise y conjetura de errores) aplicadas según los factores observados en el código. Los datos de paciente usados en los tests son ficticios.

## 1. Objetivo y alcance

Comprobar que, después de guardar una reprogramación válida, el servidor intenta notificar al paciente por el canal elegido y registra una notificación `CITA` mediante la infraestructura del CdU5. Verificar que un rechazo funcional, un error interno al persistir la cita y un resultado parcial o incierto de la notificación se distinguen tanto en el servidor como en el cliente.

El alcance de estas pruebas es el flujo existente `POST /citas/{idCita}/reprogramacion`, el servicio específico de notificación de cita, el controlador de reprogramación y los cambios de canal y presentación en el cliente. La búsqueda y las reglas generales de reprogramación del CdU26 siguen documentadas en [`CdU26-diseno-pruebas.md`](CdU26-diseno-pruebas.md); las reglas del servicio genérico y del historial se mantienen en [`CdU5-diseno-pruebas.md`](CdU5-diseno-pruebas.md).

No se prueba una pasarela externa real. El flujo de servidor usa repositorios en memoria y una pasarela falsa. Las pruebas de ruta levantan un Javalin local y envían HTTP a localhost.

## 2. Contrato observado y oráculo HTTP

El resultado del cuerpo mantiene `correcto`, `mensaje` y `estadoNotificacion`. El código HTTP expresa además si la petición se rechazó o falló internamente:

| Situación | HTTP | `correcto` | Estado de notificación | Oráculo y postcondición |
|---|---:|---|---|---|
| Cita actualizada; aviso enviado | 200 | `true` | `ENVIADA` | La cita queda con la nueva fecha y se registra el aviso `CITA`. |
| Cita actualizada; aviso no enviado | 200 | `true` | `NO_ENVIADA` | La cita queda reprogramada; no se registra como entregado un aviso fallido y el cliente muestra advertencia. |
| Cita actualizada; entrega o registro del historial no confirmados | 200 | `true` | `NO_CONFIRMADA` | La cita permanece reprogramada; el mensaje no afirma que el aviso se haya entregado ni que no se entregara. |
| Datos mal formados o rechazo funcional | 400 | `false` | `NO_APLICA` | La cita no cambia y no se intenta notificar. |
| Excepción interna al guardar/actualizar la cita | 500 | `false` | `NO_APLICA` | No se informa un rechazo del cliente; no se intenta notificar si el guardado no finalizó. El cuerpo no revela el detalle interno. |

Un fallo al guardar el historial de notificaciones ocurre después de que la pasarela pudo aceptar el aviso. Ese caso produce `NO_CONFIRMADA` y no revierte la cita.

## 3. Unidades bajo prueba y dependencias

| Unidad | Dependencias simuladas o locales | Pruebas que existen |
|---|---|---|
| `ServicioReprogramacionCitasImpl.reprogramarYNotificar` | `CitaRepositorioEnMemoria`, `PacienteRepositorioEnMemoria`, `NotificacionRepositorioEnMemoria` o un repositorio falso, pasarela falsa y reloj fijo | `ServicioReprogramacionCitasImplCdU6Test` |
| `ControladorReprogramacionCitas.reprogramarCita` | Doble `ServicioReprogramacionCitas` | `ControladorReprogramacionCitasCdU26Test` |
| `RutasReprogramacionCitas` | Doble de servicio, Javalin local y cliente HTTP local | `RutasReprogramacionCitasCdU6Test` |
| `ClienteReprogramacionCitasHttp.reprogramarCita` | Doble local `HttpClientFalsoCdU26Test` | `ClienteReprogramacionCitasHttpCdU26Test` |
| `ControladorReprogramarCitaImpl.reprogramarCita` | Dobles de vista y cliente del CdU26 | `ControladorReprogramarCitaImplCdU26Test` |
| `VentanaReprogramarCita.obtenerDatos` | JavaFX inicializado por el fixture de ventana | `VentanaReprogramarCitaCdU26Test` |

`ControladorReprogramacionCitas.buscarCitas`, la búsqueda HTTP del cliente y sus pantallas se mantienen como regresión del CdU26; no se consideran comportamiento nuevo del CdU6.

## 4. Clases de equivalencia

| Factor | Clase válida | Clases no válidas o de error | Evidencia actual |
|---|---|---|---|
| Canal | SMS; APLICACION | Ausente o valor JSON distinto del enumerado | `SR-01`, `SR-02`, `SR-07`, `RT-02`, `VA-01`, `VA-02` |
| Reprogramación | Servicio devuelve la cita actualizada | Cita inexistente; estado no reprogramable; datos inválidos; persistencia falla | `SR-08`, `SR-09`, pruebas generales de CdU26, `SR-10`, `RT-03`, `RT-04` |
| Entrega | Pasarela acepta el aviso | Paciente inexistente; SMS sin teléfono; pasarela no disponible; historial no guardable/resultado incierto | `SR-01`–`SR-06` |
| Respuesta HTTP | 200 con resultado de reprogramación coherente | 400 con rechazo; 500 por fallo interno; JSON incompleto o canal mal formado | `RT-01`–`RT-04`, `CH-02` |
| Datos de vista | Cita, fecha, hora, motivo y canal presentes; canal seleccionable | Falta canal; fecha/hora/motivo/cita inválidos según la validación existente del CdU26 | `VA-01`, regresión `VA-EU` del CdU26 |

No se definen longitudes máximas nuevas para el CdU6. El asunto de la notificación se comprueba dentro del máximo ya establecido por CdU5; las demás restricciones de fecha, hora y motivo pertenecen a CdU26 y se especifican en su diseño.

## 5. Límites y conjetura de errores

No hay un límite numérico nuevo para canal, cita o número de incidencias (el flujo no recibe incidencias). Se consideran los errores pertinentes a las entradas y salidas existentes:

- Canal `null`, cadena JSON no reconocida, cuerpo JSON inválido y respuesta vacía o incompleta.
- Cita inexistente y fallo de `CitaRepositorio.actualizar`.
- Paciente inexistente, teléfono SMS ausente, pasarela no disponible y fallo al persistir el historial tras intentar el envío.
- Respuesta con estado HTTP incompatible con `correcto`.

El fallo de `CitaRepositorio.actualizar` se verifica con un repositorio falso que lanza `IllegalStateException`; el de historial se verifica con un repositorio falso que falla después de que la pasarela recibe el aviso. No se simula MySQL ni una pasarela remota.

## 6. Combinación de condiciones

Para el flujo específico de notificación se usa **each use**: ambos canales se prueban en el camino válido y se ejercitan por separado el rechazo, cada resultado parcial y cada fallo que cambia el resultado observable. Los escenarios “persistencia de cita falla” y “persistencia de historial falla” son distintos por orden y postcondición, por eso no se combinan en una única prueba.

La prueba HTTP del cliente mantiene los casos pairwise ya existentes del CdU26 (`CH-PW`); el factor de canal se incorporó a esos datos. No se crea un modelo PICT nuevo para CdU6: sus dos valores de canal se prueban directamente y el resto son resultados del servidor, no factores independientes de entrada que requieran cubrir pares adicionales.

## 7. Casos de prueba implementados

Cada fila es un caso individual. Las referencias corresponden a los `@DisplayName` de las clases listadas en el apartado 3.

| ID | Técnica | Entradas concretas | Resultado esperado (oráculo) | Postcondición / prueba |
|---|---|---|---|---|
| SR-01 | Each use | Cita confirmada, SMS, paciente con teléfono, pasarela disponible | `ENVIADA`; notificación `CITA` contiene ID y nueva fecha/hora | Cita actualizada; aviso guardado una vez; 1 envío |
| SR-02 | Each use | Cita confirmada, APLICACION, paciente existente, pasarela disponible | `ENVIADA`; destinatario es el DNI del paciente | Cita actualizada; aviso guardado una vez; 1 envío |
| SR-03 | Conjetura de errores | Paciente de la cita ausente, APLICACION | `NO_ENVIADA` | Cita actualizada; 0 envíos; historial vacío |
| SR-04 | Clases de equivalencia | SMS y teléfono ausente | `NO_ENVIADA`; detalle indica que falta teléfono | Cita actualizada; 0 envíos; historial vacío |
| SR-05 | Conjetura de errores | SMS y pasarela no disponible | `NO_ENVIADA` | Cita actualizada; no se guarda notificación |
| SR-06 | Conjetura de errores | APLICACION; pasarela acepta; repositorio de notificaciones lanza `IllegalStateException` | `NO_CONFIRMADA` | Cita actualizada; 1 intento de envío; no se afirma entrega confirmada |
| SR-07 | Clases inválidas | Canal `null` | `DatosReprogramacionInvalidosException` | Fecha original intacta; 0 envíos |
| SR-08 | Clases inválidas | Identificador de cita inexistente | `CitaNoEncontradaException` | 0 envíos; historial vacío |
| SR-09 | Clases inválidas | Cita `CANCELADA` | `CitaNoReprogramableException` | 0 envíos; historial vacío |
| SR-10 | Conjetura de errores | Cita válida; `CitaRepositorio.actualizar` lanza `IllegalStateException` | La excepción se propaga | 0 envíos y ningún registro de aviso |
| CR-01 | Each use | Servicio devuelve cita reprogramada y estado `NO_ENVIADA` | Resultado correcto `true`, estado `NO_ENVIADA`, mensaje de aviso parcial | No se transforma el fallo de notificación en rechazo |
| CR-02 | Conjetura de errores | El servicio lanza `IllegalStateException` | Se propaga al límite HTTP | La ruta puede clasificarlo como error interno, no como 400 |
| RT-01 | Each use / integración HTTP local | POST con canal `APLICACION`; el servicio devuelve `NO_CONFIRMADA` | HTTP 200, `correcto=true`, estado `NO_CONFIRMADA` | Canal recibido; reprogramación preservada |
| RT-02 | Conjetura de errores | POST con canal `CORREO` | HTTP 400 | Servicio no recibe un canal válido |
| RT-03 | Each use / integración HTTP local | POST SMS; servicio rechaza con `CitaNoReprogramableException` | HTTP 400, `correcto=false`, `NO_APLICA` | Rechazo funcional, sin notificación |
| RT-04 | Conjetura de errores / integración HTTP local | POST SMS; servicio lanza `IllegalStateException` al persistir | HTTP 500, `correcto=false`, mensaje genérico | No se revela la excepción interna |
| CH-01 | Each use | Respuesta HTTP 200 con `correcto=true`, `NO_ENVIADA`; petición APLICACION | Se conserva el estado parcial y JSON de petición incluye `canal=APLICACION` | Cliente HTTP no convierte el parcial en éxito de entrega |
| CH-02 | Conjetura de errores | HTTP 200 con cuerpo `{}` | `ErrorComunicacionException` | No se devuelve un resultado incompleto como éxito |
| CC-02 | Each use | Cliente responde `correcto=true`, `NO_ENVIADA` | Vista muestra aviso, no mensaje de éxito | La tabla puede refrescarse tras reprogramar |
| CC-03 | Each use | Cliente responde `correcto=true`, `NO_CONFIRMADA` | Vista muestra advertencia de entrega no confirmada | No se afirma que no se entregó |
| VA-01 | Clases inválidas | Formulario válido excepto canal sin seleccionar | `obtenerDatos()` devuelve `null` | No se puede iniciar la petición sin elegir canal |
| VA-02 | Each use | Formulario válido y canal APLICACION | Devuelve datos con APLICACION | Canal queda incluido en la petición de reprogramación |

La clase de rutas contiene además el caso heredado `RT-03` de rechazo funcional. Los tests del CdU26 conservan sus propios casos pairwise para el resto de datos de búsqueda y reprogramación.

## 8. Trazabilidad y límites de cobertura

| Criterio de aceptación de #158–#160 | Casos que lo comprueban |
|---|---|
| Avisar tras reprogramar y respetar el canal | `SR-01`, `SR-02`, `RT-01`, `CH-01`, `VA-02` |
| Guardar la notificación como `CITA` y en historial CdU5 | `SR-01`, `SR-02` |
| No avisar si la reprogramación se rechaza | `SR-08`, `SR-09`, `RT-03` |
| Informar de paciente ausente, SMS sin teléfono o pasarela caída | `SR-03`, `SR-04`, `SR-05` |
| Distinguir error de persistencia de cita de rechazo funcional | `SR-10`, `CR-02`, `RT-04` |
| Mantener la cita ante fallo del historial y no afirmar entrega | `SR-06`, `RT-01`, `CC-03` |
| Validar canal y respuestas del servidor | `SR-07`, `RT-02`, `CH-02`, `VA-01` |

Los tests locales existentes no cubren la ejecución contra MySQL ni contra una pasarela real. Tampoco prueban los códigos HTTP del servicio de notificación mediante un servidor de producción; sí verifican el camino de persistencia de la cita en el servicio y el mapeo de excepción a HTTP 500 mediante la ruta local.
