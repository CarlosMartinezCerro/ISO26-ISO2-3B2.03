# CdU20 · Registrar realización de prueba: diseño de pruebas

Requisito de referencia: Req11, registrar la realización de una prueba y las incidencias que se produzcan. El médico es el actor. El diseño mantiene el alcance aprobado: una realización asociada a una cita existente, incidencias opcionales, estado final `REALIZADA`; solo se puede registrar desde `ASIGNADA` o `CONFIRMADA`. No se registran imágenes, informes, citas ni identidad del médico.

## Alcance y unidades

| Módulo | Clase / método | Entradas | Salidas observables | Dobles / dependencias |
|---|---|---|---|---|
| Servidor | `ServicioRealizacionPruebaImpl.buscarCita`, `registrarRealizacion` | id de cita; estado; incidencias opcionales | cita leída o actualizada; `DatosRealizacionInvalidosException`, `CitaNoEncontradaException`, `EstadoCitaNoRealizableException`, `IllegalStateException` | repositorio en memoria para el flujo; repositorio falso Mockito para error de persistencia |
| Servidor | `CitaRepositorioEnMemoria.registrarRealizacion`, `buscarRealizacionPorCita` | cita y registro de realización | estado actualizado y registro asociado, o `false` ante cita/estado no válido | ninguna |
| Servidor | `CitaRepositorioMySql.registrarRealizacion`, `buscarRealizacionPorCita` | conexión, estado actualizado, incidencias | commit y registro; `false` sin fila elegible; `IllegalStateException` ante `SQLException` | dobles JDBC Mockito; sin MySQL externo |
| Servidor | `ControladorRealizacionPrueba` | id, DTO, servicio | delegación o excepción del servicio | servicio falso / Mockito |
| Servidor | `RutasRealizacionPrueba` | GET/POST, ruta, JSON | GET 200/404; POST 201/400/404/500 y JSON | Javalin local, servicio/repositorio controlados |
| Cliente | `ClienteRealizacionPruebaHttp.buscarCita`, `registrarRealizacion` | URL, id, DTO; estado/cuerpo HTTP | `CitaPaciente`; `ErrorComunicacionException` por estado, JSON o transporte | servidor HTTP local JDK, puerto efímero |
| Cliente | `ControladorRealizarPruebaImpl.buscarCita`, `registrarRealizacion` | datos de vista; respuesta o error del cliente; bandera de envío | actualiza vista y comunica éxito/error; evita envío duplicado | vista y cliente falsos |
| Cliente | `VentanaRealizarPrueba` | campos, cita mostrada, callbacks | datos leídos, cita visible, botón habilitado/deshabilitado y mensaje | JavaFX del fixture `JavaFxEnTests` |

Las interfaces y records no contienen lógica propia. Los diálogos no se abren en las pruebas; el controlador se comprueba con una vista falsa. Las rutas se verifican aparte de las unidades con HTTP local.

## Clases de equivalencia y valores límite ligeros

| Variable | Válidas | Inválidas / límite | Oráculo |
|---|---|---|---|
| Identificador de cita | cita existente con id no blanco | `null`, vacío, espacios; id no existente | dato válido busca o registra; blanco se rechaza; inexistente no se registra |
| Estado de cita | `ASIGNADA`, `CONFIRMADA` | `REALIZADA`; cita ya no elegible | válida pasa a `REALIZADA`; estado no permitido se rechaza y no crea otra realización |
| Incidencias | texto; ausencia (`null`) | texto con espacios exteriores | opcional, se conserva si está presente; no se inventa longitud ni regla de formato |
| Respuesta HTTP | GET 200, POST 201 con Cita JSON | error HTTP, cuerpo vacío/mal formado | solo respuesta esperada y parseable se acepta |
| Transporte | respuesta local | `IOException`, interrupción | error de comunicación; la interrupción conserva el flag |
| Envío | un envío activo | invocación reentrante durante envío | una única llamada remota |

Variante ligera: solo se prueban los bordes definidos por el contrato (id obligatorio, estados permitidos, estados terminales, HTTP esperado); no se inventan máximos de caracteres ni reglas clínicas.

## Conjetura de errores

Se cubren identificador blanco, cita inexistente, cita ya realizada, persistencia fallida, JSON mal formado, HTTP 4xx y error del servidor. También se comprueba que una respuesta fallida no active el mensaje de éxito. Incidencias vacías o solo espacios se normalizan en la vista a `null`, sin imponer validación funcional adicional.

## Combinatoria

Se usa **each use** para las rutas, las interacciones del controlador y las salidas de la ventana. Se usa **pairwise** en dos unidades con tres variables:

- Servicio: existencia de cita × estado elegible × incidencias; modelo y semilla `CdU20-SR.pict.txt` y `CdU20-SR.semilla.txt`.
- Cliente HTTP: operación GET/POST × éxito/error HTTP × cuerpo válido/malformado; modelo y semilla `CdU20-CH.pict.txt` y `CdU20-CH.semilla.txt`.

Las filas ejecutables se guardan bajo `servidor/src/test/resources/cdu20/` y `cliente/src/test/resources/cdu20/`, y se consumen con `@CsvFileSource`. La semilla manual deja reproducible la selección de pares; no requiere instalar PICT.

## Condiciones compuestas: cobertura de decisiones

| Decisión | Condiciones | Tabla de verdad | Casos |
|---|---|---|---|
| Registrar servicio | A: cita existe; B: estado permite realización | A B → continua: 0 0→0, 0 1→0, 1 0→0, 1 1→1 | `S-PW-01..04`, `S-CJ-01..03` |
| Aceptar respuesta HTTP del cliente | A: GET y HTTP 200; B: POST y HTTP 201 | A B → acepta: 1 0→1, 0 1→1, 0 0→0 | `CH-EU-01`, `CH-EU-02`, `CH-PW-02`, `CH-PW-04` |
| Permitir registro en vista | A: cita ya realizada; B: envío en curso | A B → deshabilita: 0 0→0, 0 1→1, 1 0→1, 1 1→1 | `VW-EU-01..03`; envío controlado por `CC-EU/CJ` |

La tabla de respuesta HTTP representa las dos formas válidas de aceptación. El cuerpo JSON se prueba como una variable independiente en pairwise y con conjetura de errores.

## Casos ejecutables

| ID | Técnica | Entrada | Oráculo / postcondición |
|---|---|---|---|
| S-EU-01..02 | Each use | estado permitido, incidencias con y sin texto | cita y repositorio quedan `REALIZADA`; realización asociada |
| S-PW-01..04 | Pairwise | filas del modelo de servicio | éxito solo cuando existe cita y el estado permite; error específico en otro caso |
| S-CJ-01..04 | Clases inválidas / conjetura | id blanco, cita inexistente, estado terminal, repositorio fallido | rechazo específico; el fallo de persistencia se propaga |
| RT-EU-01..02 | Each use / HTTP | GET cita; POST realización | 200 con cita; 201 con cita `REALIZADA` |
| RT-CJ-01..03 | Conjetura | cita ausente, JSON mal formado, persistencia fallida | 404, 400, 500; no se responde como éxito |
| CH-EU-01..02 | Each use | GET y POST exitosos | rutas, métodos y JSON correctos; cita parseada |
| CH-PW-01..04 | Pairwise | tres factores del cliente HTTP | combina niveles; los estados/cuerpos no aceptados causan `ErrorComunicacionException` |
| CH-CJ-01..02 | Conjetura | error HTTP, respuesta mal formada | excepción de comunicación |
| CC-EU-01..02 | Each use | búsqueda y envío correctos | vista recibe cita y éxito solo después de POST correcto |
| CC-CJ-01..05 | Conjetura / inválidos | id vacío, sin buscar, id cambiado, error remoto, envío reentrante | sin llamada incorrecta; error visible; a lo sumo un POST |
| VW-EU-01..05 | Each use | estados, formulario y callbacks | campos visibles; no permite repetir una cita realizada; callbacks ejecutados |

## Dudas

No quedan decisiones funcionales pendientes dentro del diseño aprobado. La cita `REPROGRAMADA` se incorporará como elegible cuando se integre CdU26, según la coordinación acordada; no se incluye en el modelo actual.
