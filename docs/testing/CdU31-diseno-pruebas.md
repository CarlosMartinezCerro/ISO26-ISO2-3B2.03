# CdU31 · Gestionar huecos de agenda: diseño de las pruebas

Requisito: RF-22, el personal administrativo gestiona los huecos de agenda.
Responsable: Lucas Cano · Iteración 6 · Issues #198 (#199 servidor, #200 cliente).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU28-diseno-pruebas.md` y `CdU8-diseno-pruebas.md`. Todos los DNI son ficticios (RGPD).

**Contexto.** El CdU31 trabaja sobre las agendas del CdU28 (D-021): cada agenda de un médico para un día se divide en huecos de la duración de una cita (30 minutos, `Cita.DURACION`). Cada hueco está **libre**, **ocupado** (tiene una cita no cancelada que se solapa con él) o **bloqueado** por el personal administrativo con un motivo. El administrativo consulta los huecos, bloquea uno libre y desbloquea uno bloqueado (D-028). Además cierra el **PX-3 del CdU28**: el CdU25 (asignar cita) y el CdU26 (reprogramar) rechazan una cita que caiga en un hueco bloqueado.

Reutiliza del CdU28 `AgendaMedicoRepositorio`, `AgendaMedico.contiene` y `AgendaNoEncontradaException`; de las citas, `CitaRepositorio.buscarEntreFechas`, `Cita.DURACION` y `HuecoOcupadoException` (CdU25); y `RegistroMedicos` con `UsuarioNoMedicoException` (CdU13/CdU14).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D2`, `H5`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades del servidor: `SB` `bloquearHueco`, `SQ` `consultarHuecos`, `SU` `desbloquearHueco`, `SC` constructores del servicio, `BS` `BloqueoHueco.seSolapaCon`, `BR` repositorio de bloqueos, `PA` asignar cita en hueco bloqueado (CdU25), `PR` reprogramar a un hueco bloqueado (CdU26), `CH` controlador, `CK` su constructor, `RH` rutas (integración). Unidades del cliente: `HH` cliente HTTP, `HK` sus constructores, `KQ` `consultarHuecos`, `KB` `bloquearHueco` y `KU` `desbloquearHueco` del controlador, `KK` su constructor, `VF` campos, `VS` selección y detalle, `VM` mostrar/limpiar y `VB` botones de la ventana. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `VL` valores límite, `CJ` conjetura de errores.
- `x×200` es la letra x repetida 200 veces.
- Médico registrado: `00000001R`. Reloj fijo: 15/03/2027 10:00 (HOY). Agenda de prueba: 09:00-11:00 en SALA-1, con cuatro huecos (09:00, 09:30, 10:00 y 10:30).

---

## 1. Pseudocódigo

### 1.1 `ServicioHuecosAgendaImpl` (servidor)

```
constructor(agendas, citas, bloqueos, medicos)  -> constructor(..., reloj del sistema)
constructor(agendas, citas, bloqueos, medicos, reloj): si alguno es null -> NullPointerException

validarMedico(dni)
    d1: si dni es null O está en blanco -> DatosHuecoInvalidos
    dni <- dni sin espacios y en mayúsculas
    d2: si no es un médico registrado -> UsuarioNoMedico

consultarHuecos(dni, fecha)
    validarMedico(dni)
    d3: si fecha es null -> DatosHuecoInvalidos
    d7: si el médico no tiene agenda ese día -> AgendaNoEncontrada
    citas <- citas de ese día no canceladas que la agenda contiene (misma sala y dentro de la franja)
    para cada inicio desde agenda.inicio, mientras inicio < agenda.fin, de 30 en 30 minutos:
        si alguna cita se solapa con [inicio, inicio + 30)    -> OCUPADO (con el id de la cita)
        si no, si hay un bloqueo a esa hora                   -> BLOQUEADO (con el motivo)
        si no                                                 -> LIBRE

bloquearHueco(dni, fecha, hora, motivo)
    validarMedico(dni)
    d3: si fecha es null -> DatosHuecoInvalidos
    d4: si fecha < hoy -> DatosHuecoInvalidos
    d5: si motivo es null O está en blanco -> DatosHuecoInvalidos
    d6: si longitud(motivo sin espacios en los extremos) > 200 -> DatosHuecoInvalidos
    d7: si no hay agenda -> AgendaNoEncontrada
    d8: si hora es null -> DatosHuecoInvalidos
    d9: si hora < agenda.inicio O hora >= agenda.fin -> DatosHuecoInvalidos
    d10: si segundos(hora) != 0 O nanos(hora) != 0 O minutos desde agenda.inicio no son múltiplo de 30
         -> DatosHuecoInvalidos
    d11: si una cita no cancelada se solapa con el hueco -> HuecoOcupado
    d12: si el hueco ya está bloqueado -> HuecoYaBloqueado
    guardar BloqueoHueco(dni, fecha, hora, sala de la agenda, motivo recortado) y devolver el hueco BLOQUEADO

desbloquearHueco(dni, fecha, hora)
    validarMedico(dni), d3, d4, d7, d8, d9 y d10 como en bloquearHueco
    d13: si no había bloqueo a esa hora -> HuecoNoBloqueado
    devolver el hueco LIBRE
```

### 1.2 `BloqueoHueco.seSolapaCon` y PX-3 (servidor)

```
seSolapaCon(salaCita, inicio, duracion)
    d14: si salaCita es null O inicio es null O duracion es null O la sala (sin espacios, sin mayúsculas) es otra
         -> falso
    d15: devolver inicio < finBloqueo Y inicioBloqueo < inicio + duracion

ServicioCitasImpl.asignarCita (CdU25), después de comprobar que la sala no tiene otra cita:
    d16: si bloqueos.existeBloqueo(sala, fechaHora, 30 min) -> HuecoBloqueado (subclase de HuecoOcupado)
ServicioReprogramacionCitasImpl.reprogramar (CdU26), después de comprobar el solapamiento:
    d17: si bloqueos.existeBloqueo(sala, nuevaFechaHora, 30 min) -> HuecoBloqueado
Los constructores anteriores de los dos servicios usan un repositorio de bloqueos vacío (regresión).
```

### 1.3 `ControladorHuecosAgenda` (servidor) y `RutasHuecosAgenda`

```
consultarHuecos(dni, fecha) / bloquearHueco(dni, fecha, hora, datos) / desbloquearHueco(dni, fecha, hora)
    intentar
        fecha <- aaaa-mm-dd (recortada); si no se puede leer -> DatosHuecoInvalidos
        hora <- HH:mm exacto (recortada); si no -> DatosHuecoInvalidos
        (bloquear) d18: si datos es null -> DatosHuecoInvalidos
        llamar al servicio; devolver (200, correcto, mensaje, agenda, huecos)
    DatosHuecoInvalidos -> 400 · UsuarioNoMedico -> 403 · AgendaNoEncontrada -> 404
    HuecoOcupado, HuecoYaBloqueado o HuecoNoBloqueado -> 409
    cualquier otra RuntimeException -> 500 con ERROR_INTERNO
Rutas: GET .../agenda/{fecha}/huecos · POST y DELETE .../huecos/{hora}/bloqueo; cuerpo que no es JSON -> 400
```

### 1.4 Cliente: `ClienteHuecosAgendaHttp`, `ControladorGestionarHuecosImpl` y `VentanaGestionarHuecos`

```
Cliente HTTP:
    d19: si dni es null O fecha es null -> IllegalArgumentException (no se envía nada)
    d20: (bloquear/desbloquear) si hora es null -> IllegalArgumentException
    GET / POST {"motivo"} / DELETE; URL sin esquema -> ErrorComunicacion (no se envía nada)
    cuerpo null -> ErrorComunicacion · IOException -> ErrorComunicacion
    InterruptedException -> se marca el hilo y ErrorComunicacion
Controlador:
    d21: si DNI vacío O fecha null -> mostrarError(DIA_INCOMPLETO)
    consultar: correcto -> mostrarHuecos · rechazo -> limpiarHuecos y mostrarError
    bloquear:   d22: sin hueco seleccionado -> SIN_HUECO · d23: hueco no LIBRE -> NO_LIBRE
                d24: motivo vacío -> SIN_MOTIVO · correcto -> mostrarHuecos y mostrarExito · rechazo -> mostrarError
    desbloquear: d22 · d25: hueco no BLOQUEADO -> NO_BLOQUEADO · igual que bloquear
    fallo de comunicación o resultado null -> mostrarError(SIN_CONEXION)
Ventana:
    obtenerFecha: dd/mm/aaaa estricta, vacía o incorrecta -> null
    detalle(hueco): d26: con cita -> "Cita X" · d27: con motivo -> motivo · si no -> ""
    mostrarHuecos: d28: agenda null -> limpiarHuecos
```

## 2. Unidades de prueba

| Unidad | Método | Clase de prueba |
|---|---|---|
| SB, SQ, SU, SC | `ServicioHuecosAgendaImpl` | `ServicioHuecosAgendaImplCdU31Test` |
| BS, BR | `BloqueoHueco`, `BloqueoHuecoRepositorioEnMemoria` | `BloqueoHuecoCdU31Test` |
| PA, PR | `ServicioCitasImpl`, `ServicioReprogramacionCitasImpl` (PX-3) | `CitasEnHuecoBloqueadoCdU31Test` |
| CH, CK | `ControladorHuecosAgenda` | `ControladorHuecosAgendaCdU31Test` |
| RH | `RutasHuecosAgenda` (integración) | `RutasHuecosAgendaCdU31Test` |
| HH, HK | `ClienteHuecosAgendaHttp` | `ClienteHuecosAgendaHttpCdU31Test` |
| KQ, KB, KU, KK | `ControladorGestionarHuecosImpl` | `ControladorGestionarHuecosImplCdU31Test` |
| VF, VS, VM, VB | `VentanaGestionarHuecos` | `VentanaGestionarHuecosCdU31Test` |

### Exclusiones justificadas

- `Hueco`, `HuecosAgenda`, `EstadoHueco`, `DatosBloqueoHueco`, `ResultadoHuecosAgenda` y las excepciones no tienen decisiones; se ejercitan a través de SB, SQ, CH y HH.
- Los diálogos de la ventana (`mostrarExito`, `mostrarError`) bloquean hasta que alguien los cierra; se sustituyen por una vista falsa en KQ, KB y KU.
- `Servidor.main` solo conecta las piezas; la conexión del CdU31 se comprueba en RH con `Servidor.crear`.

## 3. Variables que influyen en cada método

| Unidad | Variables |
|---|---|
| SB | DNI (D), fecha (F), hora (H), motivo (M), estado del hueco y de la agenda (E) |
| SQ | DNI (D), fecha (F), citas y bloqueos de la agenda |
| SU | DNI (D), fecha (F), hora (H), si el hueco está bloqueado |
| BS | sala, inicio y duración de la cita |
| PA, PR | hora y sala de la cita respecto al hueco bloqueado |
| CH | operación, texto de la fecha y de la hora, respuesta del servicio |
| HH | operación (P), respuesta del servidor (R), URL (U), argumentos null |
| KQ, KB, KU | datos de la vista (V), hueco seleccionado, respuesta del cliente (R) |
| VF, VS | texto de cada campo, hueco seleccionado |

## 4. Valores de prueba

Técnicas: clases de equivalencia (CE), valores límite (VL) y conjetura de errores (CJ).

### 4.1 SB · `bloquearHueco`

| Var. | Código | Valor | Clase | Técnica |
|---|---|---|---|---|
| D | D1 | `00000001R` (médico registrado) | válida | CE |
| D | D2 | `␣00000001r␣` | válida (se recorta y pasa a mayúsculas) | CJ |
| D | D3 | `null` | no válida | CE |
| D | D4 | `""` | no válida | VL (longitud 0) |
| D | D5 | `␣` | no válida | CJ |
| D | D6 | `12345678Z` (no es médico) | no válida | CE |
| F | F1 | HOY (15/03/2027) | válida | VL (primer día gestionable) |
| F | F2 | MAÑANA | válida | CE |
| F | F3 | AYER | no válida | VL (último día no gestionable) |
| F | F4 | `null` | no válida | CE |
| H | H1 | 09:00 | válida (primer hueco) | VL (= inicio) |
| H | H2 | 10:30 | válida (último hueco) | VL (= fin − 30) |
| H | H3 | 11:00 | no válida (fin de la agenda) | VL (= fin) |
| H | H4 | 08:30 | no válida (antes de la agenda) | VL (inicio − 30) |
| H | H5 | 09:15 | no válida (no empieza ningún hueco) | CJ |
| H | H6 | `null` | no válida | CE |
| H | H7 | 10:00 | válida | CE |
| M | M1 | `Mantenimiento de la sala` | válida | CE |
| M | M2 | `x` | válida | VL (mínimo) |
| M | M3 | `x×200` | válida | VL (máximo) |
| M | M4 | `x×201` | no válida | VL (máximo + 1) |
| M | M5 | `null` | no válida | CE |
| M | M6 | `""` | no válida | VL (longitud 0) |
| M | M7 | `␣` | no válida | CJ |
| M | M8 | `␣` + `x×200` + `␣` | válida (202 con espacios, 200 sin ellos) | VL + CJ |
| E | E1 | hueco libre | válida | CE |
| E | E2 | hueco con una cita ASIGNADA | no válida (ocupado) | CE |
| E | E3 | hueco ya bloqueado | no válida | CE |
| E | E4 | hueco con una cita CANCELADA | válida (la cancelada no ocupa) | CJ |
| E | E5 | el médico no tiene agenda ese día | no válida | CE |
| E | E6 | cita a las 09:45 (ocupa los huecos de 09:30 y 10:00) | depende de la hora | CJ |

Valores límite extra de la hora: 10:59 (dentro de la agenda pero no es inicio de hueco). MC/DC de d10: 09:00:30 (segundos), 09:00:00.000000001 (nanosegundos) y 09:10 (resto de minutos).

### 4.2 SQ y SU

SQ y SU usan los mismos valores de D y F que SB, y para SU los de H. Además, SQ combina en una misma agenda un hueco ocupado, uno bloqueado, una cita cancelada, una cita de otra sala y un bloqueo de otro día; y comprueba que un día pasado se puede consultar.

### 4.3 CH · `ControladorHuecosAgenda`

| Variable | Valores |
|---|---|
| Fecha (texto) | `2027-03-16` (CE) · `␣2027-03-16␣` (CJ) · `16/03/2027` (formato del usuario, no de la API) · `2027-02-30` (fecha imposible, VL) · `""` (VL) |
| Hora (texto) | `10:00` (CE) · `␣10:00␣` (CJ) · `9:00` (falta el cero) · `10:00:00` (con segundos) · `24:00` y `10:60` (VL fuera de rango) · `""` (VL) |
| Respuesta del servicio | correcto (200) · DatosHuecoInvalidos (400) · UsuarioNoMedico (403) · AgendaNoEncontrada (404) · HuecoOcupado, HuecoYaBloqueado o HuecoNoBloqueado (409) · otra RuntimeException (500) |

### 4.4 HH · `ClienteHuecosAgendaHttp`

| Var. | Código | Valor |
|---|---|---|
| P | P1, P2, P3 | consultar (GET), bloquear (POST), desbloquear (DELETE) |
| R | R1 | 200 con agenda y dos huecos (y un campo desconocido que se ignora) |
| R | R2 | 409 con `correcto=false` |
| R | R3 | `IOException` |
| R | R4 | `InterruptedException` |
| R | R5 | cuerpo `null` · R6: cuerpo que no es JSON |
| U | U1 | `http://localhost:7070/` (con barra final, que se quita) · U2: `localhost 7070` (sin esquema) |

### 4.5 KQ, KB y KU · `ControladorGestionarHuecosImpl`

| Var. | Código | Valor |
|---|---|---|
| V | V1 | DNI `00000001R`, fecha 16/03/2027, motivo `Avería` |
| V | V2 | DNI en blanco · V3: fecha null · V4: motivo vacío · V5: DNI null |
| Hueco | LIBRE, OCUPADO, BLOQUEADO, NINGUNO (sin selección) | |
| R | R1 | correcto · R2: rechazo · R3: `ErrorComunicacion` · R4: `null` |

### 4.6 VF y VS · `VentanaGestionarHuecos`

Fecha: `16/03/2027` (CE), `␣16/03/2027␣` (CJ), `29/02/2027` (no bisiesto, VL), `29/02/2028` (bisiesto, VL), `2027-03-16` (formato de la API) y `""`. Detalle: hueco ocupado, bloqueado y libre.

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SB | D × F × H × M × E = 6 × 4 × 7 × 8 × 6 | 8.064 |
| SB solo con valores válidos | 2 × 2 × 3 × 4 × 6 | 288 |
| CH | 3 operaciones × 5 fechas × 7 horas × 7 respuestas | 735 |
| HH | 3 × 6 × 2 | 36 |
| KQ, KB, KU | 3 acciones × 5 vistas × 4 huecos × 4 respuestas | 240 |

## 6. Each use

### 6.1 SB

Ocho casos, porque M es la variable con más valores (8). Los demás valores se reparten en orden. Como se incluyen los valores no válidos, varios casos acaban en la primera validación que falla (enmascaramiento): por eso los valores no válidos se prueban también uno a uno en los apartados 8 y 9. Fichero: `servidor/src/test/resources/cdu31/sb-eachuse.csv`.

| Caso | D | F | H | M | E | Resultado esperado |
|---|---|---|---|---|---|---|
| SB-EU-01 | D1 | F1 | H1 | M1 | E1 | OK |
| SB-EU-02 | D2 | F2 | H2 | M2 | E2 | OCUPADO |
| SB-EU-03 | D3 | F3 | H3 | M3 | E3 | DATOS (DNI null) |
| SB-EU-04 | D4 | F4 | H4 | M4 | E4 | DATOS (DNI vacío) |
| SB-EU-05 | D5 | F1 | H5 | M5 | E5 | DATOS (DNI en blanco) |
| SB-EU-06 | D6 | F2 | H6 | M6 | E6 | NO_MEDICO |
| SB-EU-07 | D1 | F3 | H7 | M7 | E1 | DATOS (día pasado) |
| SB-EU-08 | D2 | F4 | H1 | M8 | E2 | DATOS (fecha null) |

### 6.2 SQ y SU

SQ-EU-01 (agenda con huecos libres, ocupados, bloqueados y una cita cancelada), SQ-EU-02 (día pasado), SU-EU-01 (desbloquear deja el hueco libre).

### 6.3 CH

Un caso por código HTTP y operación: CH-EU-01 a CH-EU-11 (200 en las tres operaciones, 400, 403, 404, 409 con cita, 409 ya bloqueado, 409 no bloqueado, 400 sin cuerpo y 500 con un servicio que falla).

### 6.4 HH

HH-EU-01 a HH-EU-03 (cada operación con su método y su ruta), HH-EU-04 (cuerpo JSON del bloqueo) y HH-EU-05 (rechazo del servidor).

### 6.5 KQ, KB y KU

KQ-EU-01 a 04, KB-EU-01 a 04 y KU-EU-01 a 03: cada respuesta del cliente (R1 a R4) con datos correctos.

## 7. Pairwise

### 7.1 SB

Solo con los valores **válidos** de D, F, H y M y los seis estados de E (incluir los no válidos haría que casi todos los casos acabaran en la misma excepción y taparan los pares; los no válidos se cubren en 6.1, 8 y 9). El mínimo es 4 × 6 = 24 (M × E). Generado con PICT (modelo `docs/testing/CdU31-SB.pict.txt`, semilla en `CdU31-SB.semilla.txt`): **24 casos** que cubren todos los pares. Fichero: `servidor/src/test/resources/cdu31/sb-pairwise.csv`. Resultados: 11 OK, 5 OCUPADO, 4 YA_BLOQUEADO y 4 NO_ENCONTRADA.

### 7.2 Comprobación con PICT

```
pict docs/testing/CdU31-SB.pict.txt /r:3131
```

## 8. Cobertura de decisiones

### 8.1 SB

SB-DC-01 a SB-DC-13: cada caso hace verdadera una decisión (d1 a d12) después de que las anteriores hayan sido falsas, y el último las deja todas falsas (bloqueo correcto).

| Caso | Decisión V | Resultado |
|---|---|---|
| SB-DC-01 | d1 (DNI null) | DATOS |
| SB-DC-02 | d2 (no es médico) | NO_MEDICO |
| SB-DC-03 | d3 (fecha null) | DATOS |
| SB-DC-04 | d4 (día pasado) | DATOS |
| SB-DC-05 | d5 (motivo null) | DATOS |
| SB-DC-06 | d6 (motivo de 201) | DATOS |
| SB-DC-07 | d7 (sin agenda) | NO_ENCONTRADA |
| SB-DC-08 | d8 (hora null) | DATOS |
| SB-DC-09 | d9 (11:00) | DATOS |
| SB-DC-10 | d10 (09:15) | DATOS |
| SB-DC-11 | d11 (con cita) | OCUPADO |
| SB-DC-12 | d12 (ya bloqueado) | YA_BLOQUEADO |
| SB-DC-13 | ninguna | OK |

### 8.2 SQ

SQ-DC-01 a 04 (d1, d2, d3 y d7) y SQ-DC-05/06: una cita de otra sala y un bloqueo de otro día no cambian el estado (la condición del bucle toma V y F en SQ-EU-01).

### 8.3 SU

SU-DC-01 a 09: d1, d2, d3, d4, d7, d8, d9, d10 y d13. SU-CJ-01 desbloquea dos veces.

### 8.4 PX-3, controlador, cliente y ventana

PA-EU-01 a 04 y PR-EU-01 a 04 hacen d16 y d17 verdaderas y falsas. CH-DC-01 a 04, HH-DC-01 a 07, KB-DC-01 a 06, KU-DC-01 a 04, VS-DC-01 a 03 y VM-DC-01 cubren las decisiones d18 a d28.

## 9. MC/DC

Decisiones con varias condiciones (con `||` hacen falta n + 1 casos):

| Decisión | Casos | Qué demuestra cada uno |
|---|---|---|
| d1: `dni == null \|\| en blanco` | SB-MC-01 (null), SB-MC-02 (`""`), SB-MC-03 (válido) | cada condición cambia sola el resultado |
| d5: `motivo == null \|\| vacío` | SB-MC-04, SB-MC-05 (`␣`), SB-MC-06 | ídem |
| d9: `hora < inicio \|\| hora >= fin` | SB-MC-07 (08:30), SB-MC-08 (11:00), SB-MC-09 (10:00) | las dos condiciones no pueden ser V a la vez |
| d10: `segundos \|\| nanos \|\| resto` | SB-MC-10 (09:00:30), SB-MC-11 (09:00:00.000000001), SB-MC-12 (09:10), SB-MC-13 (09:30) | cada una de las tres por separado |
| d14: `sala null \|\| inicio null \|\| duración null \|\| otra sala` | BS-MC-01 a BS-MC-05 | n + 1 = 5 |
| d15: `inicio < finBloqueo && inicioBloqueo < finCita` | BS-MC-06 (C5 = F), BS-MC-07 (C6 = F), BS-MC-08 (las dos V) | con `&&` también n + 1 |
| d21: `DNI vacío \|\| fecha null` | KQ-MC-01 (en blanco), KQ-MC-03 (null), KQ-MC-02 (fecha null), KQ-EU-01 | ídem |
| d19 y d20 (cliente HTTP) | HH-MC-01/02/03 | cada argumento null por separado |

## 10. Comentario final

### Cuántos casos salen

| Criterio | SB | Sobre 8.064 |
|---|---|---|
| Producto cartesiano | 8.064 | 100 % |
| Pairwise (válidos) | 24 | 0,3 % |
| Each use | 8 | 0,1 % |
| Decisiones | 13 | — |
| MC/DC | 13 (4 nuevos respecto a decisiones) | — |

En total hay 154 pruebas en el servidor (151 unitarias y 3 de integración) y 55 en el cliente.

### Qué cobertura se alcanza

Each use se queda corto: con los valores no válidos, seis de los ocho casos acaban en la primera validación y no llegan a mirar la hora ni el estado del hueco. El pairwise sobre los válidos sí combina cada hora con cada estado (por ejemplo, la cita de las 09:45 con las tres horas válidas), y decisiones y MC/DC prueban cada validación por separado. Con todo junto se recorren todas las ramas de `ServicioHuecosAgendaImpl`.

### Cómo ha influido la implementación

- Dividir la agenda en huecos de 30 minutos desde su hora de inicio hace que los valores límite de la hora salgan directamente de la agenda de prueba (09:00, 10:30, 11:00) y añade un caso que no se ve en el enunciado: una hora dentro de la agenda que no empieza ningún hueco (09:15, 10:59).
- Que una cita «ocupe» un hueco cuando se solapa, y no solo cuando empieza a su hora, obliga al caso E6 (cita a las 09:45), que ocupa dos huecos.
- Hacer que `HuecoBloqueadoException` herede de `HuecoOcupadoException` permite cerrar el PX-3 sin tocar los controladores del CdU25 y del CdU26; por eso PA-EU-05 comprueba el mensaje a través del controlador del CdU25.

## 11. Suposiciones

- Las citas canceladas dejan libre su hueco; las asignadas, confirmadas y realizadas lo ocupan (como en el CdU28).
- Los huecos de un día pasado se pueden consultar pero no bloquear ni desbloquear (como cerrar una agenda en el CdU28).
- El bloqueo guarda la sala de la agenda en ese momento: si después se cambia la sala de la agenda, el bloqueo sigue aplicando a la sala original en el CdU25 y el CdU26.

## Anexo A. Posibles fallos y temas pendientes

| Id | Descripción | Estado |
|---|---|---|
| PX-3 (CdU28) | El CdU25 y el CdU26 no comprobaban los huecos de la agenda | Cerrado para los huecos bloqueados (D-028). Exigir que haya agenda para asignar una cita queda para el equipo: cambiaría el comportamiento del CdU25 y del CdU26 |
| PX-4 | Los bloqueos están en memoria y se pierden al reiniciar el servidor, como las agendas del CdU28 (PX-2) | Pendiente del equipo |
| PX-5 | Si se cierra una agenda (CdU28) que tiene huecos bloqueados, los bloqueos se quedan guardados y siguen impidiendo citas en esa sala a esa hora | Pendiente: decidir si cerrar la agenda borra sus bloqueos |

## Anexo B. Implementación (fase 2)

Las clases de prueba de la tabla del apartado 2 implementan todos los casos de este documento con JUnit 5 (`@Nested` por técnica, `@ParameterizedTest` con `@CsvSource` y `@CsvFileSource`, `@DisplayName` con el identificador).

## Anexo C. Resultados de la ejecución

### C.1 Primera ejecución

Antes de `mvn` se ejecutaron las pruebas que no necesitan ni Javalin ni JavaFX con un ejecutor local: 192 correctas y 0 fallidas (servicio, bloqueo, PX-3 y controlador del servidor; cliente HTTP y controlador del cliente). Quedaban pendientes de `mvn` las 3 pruebas de rutas y las 14 de la ventana.

### C.2 `mvn clean verify` y cobertura (JaCoCo)

`mvn clean verify` (08/12/2026, versión 0.35.0-SNAPSHOT) → **BUILD SUCCESS**: servidor 3715 tests y cliente 2686, 0 fallos y 0 errores; se cumplen las reglas de cobertura del proyecto. Las 209 pruebas del CdU31 pasan todas a la primera, y también las del CdU25 y el CdU26 tras añadir la comprobación del PX-3.

| Clase de prueba | Ejecuciones |
|---|---|
| `ServicioHuecosAgendaImplCdU31Test` | 100 |
| `ControladorHuecosAgendaCdU31Test` | 28 |
| `CitasEnHuecoBloqueadoCdU31Test` | 12 |
| `BloqueoHuecoCdU31Test` | 11 |
| `RutasHuecosAgendaCdU31Test` | 3 |
| `ClienteHuecosAgendaHttpCdU31Test` | 16 |
| `ControladorGestionarHuecosImplCdU31Test` | 25 |
| `VentanaGestionarHuecosCdU31Test` | 14 |
| **Total** | **209** |

| Módulo | Instrucciones | Ramas |
|---|---|---|
| Servidor, paquete `cita` | 92 % | 88 % |
| Servidor, paquete `controlador` | 86 % | 69 % |
| Servidor (total) | 83 % | 76 % |
| Cliente, paquete `cita` | 95 % | 82 % |
| Cliente, paquete `controlador` | 95 % | 92 % |
| Cliente, paquete `vista` | 86 % | 74 % |
| Cliente (total) | 87 % | 83 % |

El aviso de JaCoCo sobre `ControladorAltaPacienteImpl` (regla propia del CdU22) ya aparecía antes de este caso de uso y no lo afecta.
