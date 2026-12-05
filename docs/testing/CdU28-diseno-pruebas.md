# CdU28 · Gestionar agenda médico: diseño de las pruebas

Requisito: RF-19, el personal administrativo gestiona las agendas de los médicos para cada día.
Responsable: Lucas Cano · Iteración 4 · Issues #138 (#139 servidor, #140 cliente).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU11-diseno-pruebas.md` y `CdU27-diseno-pruebas.md`. Todos los DNI son ficticios (RGPD); los médicos son los de `RegistroMedicosSimulado` (`00000001R`, `00000002W`).

**Contexto.** El CdU28 añade la agenda de un médico para un día: franja (hora de inicio y de fin) y sala (D-021). Reutiliza las citas del CdU25 (`CitaRepositorio.buscarEntreFechas`, del CdU14), el horario del servicio y la duración de una cita del CdU26 (`Cita.HORA_APERTURA`, `HORA_CIERRE`, `DURACION`, `FueraDeHorarioException`) y la comprobación de médicos del CdU13/CdU14/CdU15 (`RegistroMedicos`, `UsuarioNoMedicoException`). Las citas de una agenda son las de su sala que empiezan y terminan dentro de la franja.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D2`, `L7`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades del servidor: `SD` `definirAgenda`, `SQ` `consultarAgenda`, `SX` `cerrarAgenda`, `SC` constructores del servicio, `AC` `AgendaMedico.contiene`, `AS` `AgendaMedico.seSolapaCon`, `CA` controlador, `CC` su constructor. Unidades del cliente: `HA` cliente HTTP, `HK` sus constructores, `KC` `consultarAgenda`, `KG` `guardarAgenda`, `KX` `cerrarAgenda` del controlador, `KK` su constructor; `VF` `obtenerFecha`, `VD` `obtenerDatosAgenda`, `VM` `mostrarAgenda`/`limpiarAgenda` y `VB` botones de la ventana. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `VL` valores límite, `CJ` conjetura de errores.
- `␣` es un espacio y `⇥` un tabulador. `S×50` es la letra S repetida 50 veces.
- Ahora es el 15/03/2027 a las 10:00 (reloj fijo). HOY = 15/03/2027, MAÑANA = 16/03/2027, AYER = 14/03/2027.

---

## 1. Pseudocódigo

### 1.1 `ServicioAgendaMedicoImpl` (servidor)

```
constructor(agendas, citas, medicos)  -> constructor(..., reloj del sistema)
constructor(agendas, citas, medicos, reloj): si alguno es null -> NullPointerException

definirAgenda(dni, fecha, inicio, fin, sala)
    validarMedico(dni):
        d1: si dni es null O dni está en blanco -> DatosAgendaInvalidos
        dni <- dni sin espacios y en mayúsculas
        d2: si NO medicos.esMedico(dni) -> UsuarioNoMedico
    validarFechaGestionable(fecha):
        d3: si fecha es null -> DatosAgendaInvalidos
        d4: si fecha es anterior a hoy -> DatosAgendaInvalidos
    validarFranja(inicio, fin):
        d5: si inicio es null O fin es null -> DatosAgendaInvalidos
        d6: si NO inicio < fin -> DatosAgendaInvalidos
        d7: si inicio < 08:00 O fin > 20:00 -> FueraDeHorario
        d8: si inicio no es múltiplo de 30 min O fin no es múltiplo de 30 min -> DatosAgendaInvalidos
    validarSala(sala):
        d9: si sala es null O sala sin espacios está vacía -> DatosAgendaInvalidos
        sala <- sala sin espacios en los extremos
        d10: si longitud(sala) > 50 -> DatosAgendaInvalidos
    nueva <- (dni, fecha, inicio, fin, sala)
    para cada otra agenda del mismo día:
        d11: si otra.dni != dni Y nueva se solapa con otra -> AgendaEnConflicto
    d12: si el médico ya tenía agenda ese día:
        fuera <- citas ASIGNADA o CONFIRMADA de la anterior que no caben en la nueva
        d13: si fuera no está vacía -> AgendaEnConflicto
    agendas.guardar(nueva); devolver nueva

consultarAgenda(dni, fecha)
    validarMedico(dni)                                  (d1, d2)
    d14: si fecha es null -> DatosAgendaInvalidos       (se pueden consultar días pasados)
    agenda <- agendas.buscar(dni, fecha); si no hay -> AgendaNoEncontrada
    citas <- citas del día que NO están CANCELADA (d15) y que caben en la agenda (d16), ordenadas por hora
    devolver (agenda, citas)

cerrarAgenda(dni, fecha)
    validarMedico(dni); validarFechaGestionable(fecha)  (d1-d4)
    agenda <- agendas.buscar(dni, fecha); si no hay -> AgendaNoEncontrada
    d17: si hay citas ASIGNADA o CONFIRMADA dentro de la agenda -> AgendaEnConflicto
    agendas.eliminar(dni, fecha); devolver agenda
```

### 1.2 `AgendaMedico` (servidor)

```
contiene(cita)
    d18: si cita es null O no tiene fecha O no tiene sala O es de otro día O de otra sala (sin
         distinguir mayúsculas) -> false
    devolver inicio(cita) >= inicio  Y  inicio(cita) + 30 min <= fecha + fin
seSolapaCon(otra)
    d19: otra no es null Y mismo día Y misma sala (sin distinguir mayúsculas)
         Y inicio < otra.fin Y otra.inicio < fin                 (tocarse no es solaparse)
```

### 1.3 `ControladorAgendaMedico` (servidor) y `RutasAgendaMedico`

```
consultarAgenda(dni, textoFecha) / definirAgenda(dni, textoFecha, datos) / cerrarAgenda(dni, textoFecha)
    intentar
        fecha <- textoFecha sin espacios en formato aaaa-mm-dd     (si no -> DatosAgendaInvalidos)
        (definir) d20: si datos es null -> DatosAgendaInvalidos
        (definir) horas <- texto sin espacios con formato exacto HH:mm (si no -> DatosAgendaInvalidos)
        llamar al servicio  (definir: después consulta la agenda para devolver sus citas)
        devolver (200, correcto, mensaje, agenda, citas)
    DatosAgendaInvalidos o FueraDeHorario -> 400 · UsuarioNoMedico -> 403 · AgendaNoEncontrada -> 404
    AgendaEnConflicto -> 409 · cualquier otra RuntimeException -> 500 con ERROR_INTERNO
Rutas: GET, PUT y DELETE /medicos/{dniMedico}/agenda/{fecha}; un cuerpo que no es JSON -> 400
```

### 1.4 `ControladorGestionarAgendaImpl` (cliente)

```
consultarAgenda() / cerrarAgenda()
    d21: si dni vacío O fecha null -> mostrarError(DIA_INCOMPLETO) y terminar
    (cerrar) d22: si NO vista.confirmarCierre -> terminar
    r <- cliente.consultar/cerrar; si ErrorComunicacion o r es null -> mostrarError(SIN_CONEXION)
    d23: si r.correcto -> consultar: mostrarAgenda · cerrar: limpiarAgenda y mostrarExito
         si no         -> consultar: limpiarAgenda y mostrarError · cerrar: mostrarError
guardarAgenda()
    datos <- vista.obtenerDatosAgenda(); d24: si es null -> mostrarError(DATOS_INCOMPLETOS)
    r <- cliente.definirAgenda(datos); si fallo o null -> SIN_CONEXION
    si r.correcto -> mostrarAgenda y mostrarExito; si no -> mostrarError
```

### 1.5 `ClienteAgendaMedicoHttp` (cliente)

```
consultar/definir/cerrar
    d25: si (datos null) O dni null O fecha null -> IllegalArgumentException (no se envía nada)
    peticion <- GET/PUT/DELETE url + /medicos/{codificar(dni)}/agenda/{aaaa-mm-dd}
                (PUT con cuerpo {"horaInicio","horaFin","sala"})
                URL sin esquema -> ErrorComunicacion (no se envía nada)
    respuesta <- http.send; r <- leer ResultadoAgendaMedico (cualquier código trae el mismo formato;
                 se ignoran los campos que el cliente no conoce)
    d26: si r es null -> ErrorComunicacion
    IOException -> ErrorComunicacion · InterruptedException -> se marca el hilo y ErrorComunicacion
```

### 1.6 `VentanaGestionarAgenda` (cliente)

```
obtenerFecha(): texto sin espacios; vacío -> null; dd/MM/yyyy estricto (31/04 no existe) o null
obtenerDatosAgenda(): d27: si dni, fecha, inicio, fin o sala vacíos (o fecha no válida) -> null
mostrarAgenda(agenda, citas): etiqueta, campos de horas y sala y tabla; limpiarAgenda(): etiqueta y tabla vacías
```

## 2. Unidades de prueba

| Unidad | Método | Clase de prueba |
|---|---|---|
| SD, SQ, SX, SC | `ServicioAgendaMedicoImpl` | `ServicioAgendaMedicoImplCdU28Test` |
| AC, AS | `AgendaMedico.contiene`, `seSolapaCon` | `AgendaMedicoCdU28Test` |
| CA, CC | `ControladorAgendaMedico` | `ControladorAgendaMedicoCdU28Test` |
| HA, HK | `ClienteAgendaMedicoHttp` | `ClienteAgendaMedicoHttpCdU28Test` |
| KC, KG, KX, KK | `ControladorGestionarAgendaImpl` | `ControladorGestionarAgendaImplCdU28Test` |
| VF, VD, VM, VB | `VentanaGestionarAgenda` | `VentanaGestionarAgendaCdU28Test` |

### Exclusiones justificadas

- `RutasAgendaMedico`: solo lee el cuerpo y responde con el código que decide el controlador. Se prueba de extremo a extremo con el servidor arrancado en `RutasAgendaMedicoTest` (guardar y consultar 200, cerrar con cita 409, cerrar sin agenda 404, médico no registrado 403, cuerpo mal formado y fecha incorrecta 400).
- `AgendaMedicoRepositorioEnMemoria`, `AgendaDia`, `DatosAgendaMedico`, `ResultadoAgendaMedico` y las excepciones: no tienen decisiones; se ejercitan a través de SD, SQ, SX, CA, HA y KC.
- Los diálogos de la ventana (`confirmarCierre`, `mostrarExito`, `mostrarError`) bloquean hasta que alguien los cierra; se sustituyen por una vista falsa en KC, KG y KX.

## 3. Variables que influyen en cada método

| Unidad | Variables |
|---|---|
| SD | DNI (D), fecha (F), hora de inicio (I), hora de fin (H), sala (L), agenda de otro médico ese día (O), agenda anterior del médico y su cita (A) |
| SQ | DNI (D), fecha (F), citas del día (estado, sala, hora) |
| SX | DNI (D), fecha (F), cita dentro de la agenda (estado) |
| AC / AS | día, hora y sala de la cita / de la otra agenda |
| CA | operación, respuesta del servicio (J), texto de la fecha, texto de las horas |
| HA | operación (P), datos (Q), respuesta del servidor (R), URL (U) |
| KC, KG, KX | DNI (V), fecha (F), confirmación (C), respuesta del cliente (R) |
| VF, VD | texto de cada campo |

## 4. Valores de prueba

Técnicas: clases de equivalencia (CE), valores límite (VL, variante pesada: límite, uno por debajo y uno por encima) y conjetura de errores (CJ).

### 4.1 SD · `ServicioAgendaMedicoImpl.definirAgenda`

| Var. | Código | Valor | Clase | Técnica |
|---|---|---|---|---|
| D | D1 | `00000001R` (médico) | válida | CE |
| D | D2 | `␣00000001r␣` | válida (se recorta y pasa a mayúsculas) | CJ |
| D | D3 | `null` | no válida | CE |
| D | D4 | `""` | no válida | VL (longitud 0) |
| D | D5 | `␣` | no válida | CJ |
| D | D6 | `12345678Z` (no es médico) | no válida | CE |
| F | F1 | HOY | válida | VL (límite) |
| F | F2 | MAÑANA | válida | VL (límite + 1) |
| F | F3 | AYER | no válida | VL (límite − 1) |
| F | F4 | `null` | no válida | CE |
| I | I1 | 08:00 | válida | VL (apertura) |
| I | I2 | 07:30 | no válida (fuera de horario) | VL (apertura − 1 tramo) |
| I | I3 | 09:00 | válida | CE |
| I | I4 | `null` | no válida | CE |
| I | I5 | 09:15 | no válida (fuera de tramo) | CE |
| H | H1 | 20:00 | válida | VL (cierre) |
| H | H2 | 20:30 | no válida (fuera de horario) | VL (cierre + 1 tramo) |
| H | H3 | 14:00 | válida | CE |
| H | H4 | `null` | no válida | CE |
| H | H5 | 09:00 (igual que I3) | no válida con I3 (franja vacía) | VL |
| H | H6 | 08:30 | válida con I1, no válida con I3 (franja al revés) | VL |
| H | H7 | 14:45 | no válida (fuera de tramo) | CE |
| L | L1 | `SALA-1` | válida | CE |
| L | L2 | `␣SALA-1␣` | válida (se recorta) | CJ |
| L | L3 | `null` | no válida | CE |
| L | L4 | `""` | no válida | VL (longitud 0) |
| L | L5 | `␣` | no válida | CJ |
| L | L6 | `S×50` | válida | VL (máximo) |
| L | L7 | `S×51` | no válida | VL (máximo + 1) |
| L | L8 | `S×49` | válida | VL (máximo − 1) |
| L | L9 | `␣` + `S×50` + `␣` | válida (52 con espacios, 50 sin ellos) | VL + CJ |
| O | O1 | ninguna | válida | CE |
| O | O2 | `00000002W`, SALA-1, 10:00-12:00 | conflicto si la franja la pisa | CE |
| O | O3 | `00000002W`, SALA-1, 14:00-16:00 | se toca con 09:00-14:00 (no es conflicto) | VL |
| O | O4 | `00000002W`, SALA-2, 09:00-14:00 | otra sala (no es conflicto) | CE |
| O | O5 | `00000002W`, `sala-1`, 10:00-12:00 | misma sala con otras mayúsculas | CJ |
| O | O6 | `00000002W`, SALA-1, 09:00-14:00, el día siguiente | otro día (no es conflicto) | CE |
| A | A1 | sin agenda anterior | válida | CE |
| A | A2 | anterior SALA-1 09:00-14:00 sin citas | válida | CE |
| A | A3 | anterior con cita `ASIGNADA` a las 13:30 en SALA-1 | conflicto si la deja fuera | CE |
| A | A4 | anterior con cita `CONFIRMADA` a las 13:30 | conflicto si la deja fuera | CE |
| A | A5 | anterior con cita `CANCELADA` a las 13:30 | no cuenta | CE |
| A | A6 | anterior con cita `REALIZADA` a las 13:30 (CdU20) | no cuenta | CE |

Además, valores límite de minuto (07:59, 08:01, 19:59, 20:01), segundos (09:00:30) y borde de la cita respecto a la nueva franja (cita a las 09:00 y a las 13:30 con franjas que la incluyen o la dejan fuera por un tramo).

### 4.2 SQ, SX y SC

- SQ: D1, D2, D3, D5, D6 × F1 (sin agenda), F2 (con agenda), F3 (día pasado con agenda), F4. Citas para el filtrado: 09:00 en `sala-1` (dentro, límite), 13:30 `REALIZADA` (dentro, acaba en el fin), 10:00 `CANCELADA`, 08:30 (antes del inicio), 13:45 (acaba después del fin), 11:00 en SALA-2, 11:00 otro día.
- SX: D1, D2, D4, D6 × F1 (sin agenda), F2, F3, F4 × cita a las 10:00 `ASIGNADA`, `CONFIRMADA`, `CANCELADA`, `REALIZADA`, ninguna, o `ASIGNADA` a las 15:00 (fuera de la franja).
- SC: cada dependencia (`agendas`, `citas`, `medicos`, `reloj`) nula por separado, y el constructor sin reloj.

### 4.3 CA · `ControladorAgendaMedico`

| Var. | Código | Valor | Resultado esperado |
|---|---|---|---|
| J | J1 | el servicio responde | 200, `correcto` y mensaje con la agenda |
| J | J2 | `DatosAgendaInvalidosException` | 400, su mensaje |
| J | J3 | `FueraDeHorarioException` | 400, su mensaje |
| J | J4 | `UsuarioNoMedicoException` | 403, su mensaje |
| J | J5 | `AgendaNoEncontradaException` | 404, su mensaje |
| J | J6 | `AgendaEnConflictoException` | 409, su mensaje |
| J | J7 | `IllegalStateException` (fallo de repositorio) | 500, `ERROR_INTERNO` |

Fecha en texto: `2027-03-16` y `␣2027-03-16␣` (válidas), `null`, `""`, `16/03/2027`, `2027-02-29` (2027 no es bisiesto), `2028-02-29` (sí lo es), `2027-13-01`. Horas en texto: `09:00`, `␣09:00`, `23:59` (válidas: la franja la valida el servicio), `9:00`, `09:00:00`, `24:00`, `09:60`, `09.00`, `null`, `""`. Datos `null` (sin cuerpo).

### 4.4 HA · `ClienteAgendaMedicoHttp`

| Var. | Código | Valor | Técnica |
|---|---|---|---|
| P | P1 / P2 / P3 | consultar (GET) / definir (PUT) / cerrar (DELETE) | CE |
| Q | Q1 | `00000001R`, 16/03/2027, 09:00, 14:00, SALA-1 | CE |
| Q | Q2 | DNI `0000␣0001/R` (espacio y barra) | CJ |
| Q | Q3 | DNI `null` | CE |
| Q | Q4 | fecha `null` | CE |
| Q | Q5 | datos `null` | CE |
| R | R1 | 200 con la agenda | CE |
| R | R2 | 409 `{"correcto":false,...}` | CE |
| R | R3 | cuerpo `null` | CJ |
| R | R4 | 500 con cuerpo HTML | CJ |
| R | R5 | `IOException` | CE |
| R | R6 | `InterruptedException` | CE |
| R | R7 | 200 con citas y campos que el cliente no conoce | CJ |
| U | U1 | `http://localhost:7070/` | CE |
| U | U2 | `localhost:7070` (sin esquema) | CJ |

Resultado esperado: con Q3, Q4 o Q5, `IllegalArgumentException` sin enviar nada; con U2, `ErrorComunicacionException` sin enviar nada; si no, R1, R2 y R7 devuelven el resultado, R3, R4 y R5 lanzan `ErrorComunicacionException` y R6 además conserva la interrupción del hilo.

### 4.5 KC, KG y KX · `ControladorGestionarAgendaImpl`

| Var. | Código | Valor |
|---|---|---|
| V | V1 / V2 / V3 / V4 | DNI `00000001R` / vacío / `␣␣␣` / `null` |
| F | F1 / F2 | fecha válida / `null` (vacía o no válida) |
| C | C1 / C2 | confirma / no confirma (solo KX) |
| R | R1 / R2 / R3 / R4 | correcto / rechazado / `null` / `ErrorComunicacionException` |

### 4.6 AC y AS · `AgendaMedico`

Agenda de referencia: 16/03/2027, SALA-1, 09:00-14:00.

- AC (cita de 30 min): empieza a las 08:59, 09:00, 09:01 (inicio −1, límite, +1); a las 13:29, 13:30, 13:31 (acaba 1 min antes, justo en el fin, 1 min después); otro día; SALA-2; `sala-1`; a las 23:45 (acaba al día siguiente); cita `null`, sin fecha o sin sala.
- AS (otra agenda): 14:00-16:00 y 07:00-09:00 (se tocan), 13:30-16:00 y 07:00-09:30 (se pisan 30 min), 10:00-12:00 (contenida), 08:00-20:00 (la contiene), otro día, SALA-2, `sala-1`, `null`. Cada caso se comprueba en los dos sentidos (simetría).

### 4.7 VF y VD · `VentanaGestionarAgenda`

- VF: `16/03/2027`, `␣16/03/2027␣`, `28/02/2027`, `29/02/2027` (no existe), `29/02/2028`, `31/04/2027` (no existe), `2027-03-16`, `1/3/2027`, `""`.
- VD: todos los campos rellenos (con espacios alrededor) y cada campo vacío o en blanco por separado.

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SD | 6 × 4 × 5 × 7 × 9 × 6 × 6 | 272.160 |
| SQ | 5 × 4 | 20 |
| SX | 4 × 4 × 6 | 96 |
| CA | 3 operaciones × 7 respuestas | 21 |
| HA | 3 × 5 × 7 × 2 | 210 |
| KC / KG / KX | 4 × 2 × 4 / 2 × 4 / 4 × 2 × 2 × 4 | 32 / 8 / 64 |

## 6. Each use

### 6.1 SD

Cada valor de D, F, I, H, L, O y A aparece al menos una vez (fila *k* = valor *k* de cada variable, volviendo a empezar cuando se acaban). El resultado lo da el oráculo (`oraculo.py`), que aplica las reglas de D-021 en el orden del pseudocódigo. «Agenda» es la que queda guardada para el médico `00000001R` ese día.

| ID | D | F | I | H | L | O | A | Resultado | Agenda |
|---|---|---|---|---|---|---|---|---|---|
| SD-EU-01 | D1 | F1 | I1 | H1 | L1 | O1 | A1 | OK | 08:00-20:00 SALA-1 |
| SD-EU-02 | D2 | F2 | I2 | H2 | L2 | O2 | A2 | HORARIO | 09:00-14:00 SALA-1 |
| SD-EU-03 | D3 | F3 | I3 | H3 | L3 | O3 | A3 | DATOS | 09:00-14:00 SALA-1 |
| SD-EU-04 | D4 | F4 | I4 | H4 | L4 | O4 | A4 | DATOS | 09:00-14:00 SALA-1 |
| SD-EU-05 | D5 | F1 | I5 | H5 | L5 | O5 | A5 | DATOS | 09:00-14:00 SALA-1 |
| SD-EU-06 | D6 | F2 | I1 | H6 | L6 | O1 | A6 | NO_MEDICO | 09:00-14:00 SALA-1 |
| SD-EU-07 | D1 | F3 | I2 | H7 | L7 | O2 | A1 | DATOS | - |

### 6.2 SQ y SX

- SQ-EU-01 a SQ-EU-08: D1·F2 OK, D2·F2 OK, D3·F2 DATOS, D5·F2 DATOS, D6·F2 NO_MEDICO, D1·F4 DATOS, D1·F3 OK (día pasado), D1·F1 NO_ENCONTRADA.
- SX-EU-01 a SX-EU-07: D1·F2 OK, D2·F2 OK, D4·F2 DATOS, D6·F2 NO_MEDICO, D1·F4 DATOS, D1·F3 DATOS (día pasado), D1·F1 NO_ENCONTRADA.

### 6.3 CA

CA-EU-01 a CA-EU-10: cada respuesta J1-J7 al menos una vez repartidas entre las tres operaciones, y CA-EU-11 comprueba el texto de los mensajes correctos y que al guardar se devuelven las citas de la franja. CC-EU-01: sin servicio.

### 6.4 HA

| ID | P | Q | R | U | Resultado | ¿Se envía? |
|---|---|---|---|---|---|---|
| HA-EU-01 | P1 | Q1 | R1 | U1 | CORRECTO | sí |
| HA-EU-02 | P2 | Q2 | R2 | U1 | RECHAZO | sí |
| HA-EU-03 | P3 | Q3 | R3 | U1 | ARGUMENTO | no |
| HA-EU-04 | P1 | Q4 | R4 | U1 | ARGUMENTO | no |
| HA-EU-05 | P2 | Q5 | R5 | U1 | ARGUMENTO | no |
| HA-EU-06 | P3 | Q1 | R6 | U1 | INTERRUMPIDA | sí |
| HA-EU-07 | P1 | Q2 | R7 | U2 | COMUNICACION | no |
| HA-EU-08 | P2 | Q1 | R3 | U1 | COMUNICACION | sí |
| HA-EU-09 | P3 | Q1 | R4 | U1 | COMUNICACION | sí |
| HA-EU-10 | P1 | Q1 | R5 | U1 | COMUNICACION | sí |
| HA-EU-11 | P2 | Q1 | R7 | U1 | CORRECTO_CITA | sí |

HK-EU-01 a HK-EU-04: URL nula, cliente HTTP nulo, barras finales de la URL y constructor con solo la URL.

### 6.5 KC, KG y KX

| ID | V | F | C | R | Llamadas a la vista (en orden) |
|---|---|---|---|---|---|
| KC-EU-01 | V1 | F1 | | R1 | mostrarAgenda |
| KC-EU-02 | V1 | F1 | | R2 | limpiarAgenda, mostrarError(mensaje) |
| KC-EU-03 | V1 | F1 | | R3 | mostrarError(SIN_CONEXION) |
| KC-EU-04 | V1 | F1 | | R4 | mostrarError(SIN_CONEXION) |
| KG-EU-01 | V1 | F1 | | R1 | mostrarAgenda, mostrarExito |
| KG-EU-02 | V1 | F1 | | R2 | mostrarError(mensaje) |
| KG-EU-03 | V1 | F1 | | R3 | mostrarError(SIN_CONEXION) |
| KG-EU-04 | V1 | F1 | | R4 | mostrarError(SIN_CONEXION) |
| KX-EU-01 | V1 | F1 | C1 | R1 | confirmarCierre, limpiarAgenda, mostrarExito |
| KX-EU-02 | V1 | F1 | C1 | R2 | confirmarCierre, mostrarError(mensaje) |
| KX-EU-03 | V1 | F1 | C1 | R3 | confirmarCierre, mostrarError(SIN_CONEXION) |
| KX-EU-04 | V1 | F1 | C1 | R4 | confirmarCierre, mostrarError(SIN_CONEXION) |

KK-EU-01 y KK-EU-02: vista nula y cliente nulo.

### 6.6 Ventana

VD-EU-01 (todos los campos), VM-EU-01 (`mostrarAgenda` rellena etiqueta, horas, sala y tabla; `limpiarAgenda` las vacía) y VB-EU-01 (cada botón ejecuta su acción, también si se pulsa dos veces).

## 7. Pairwise

### 7.1 SD

30 casos generados con PICT (`pict CdU28-SD.pict.txt /r:2028`), frente a 272.160 del producto cartesiano. Solo entran los valores **válidos** de cada variable (D1, D2 · F1, F2 · I1, I3 · H1, H3, H6 · L1, L2, L6 · O1-O5 · A1-A6): con los no válidos, más de la mitad de las filas acababan en `DATOS` por el DNI y casi ningún par de O × A llegaba a comprobarse. Los valores no válidos ya están cubiertos en each use (6.1), en valores límite y en decisiones (8 y 9). Así los 30 casos sí combinan los solapamientos (O) con las agendas anteriores (A): 14 `OK`, 11 `CONFLICTO` y 5 `DATOS` (por H6 con I3).

| ID | D | F | I | H | L | O | A | Resultado | Agenda |
|---|---|---|---|---|---|---|---|---|---|
| SD-PW-01 | D2 | F2 | I1 | H1 | L6 | O2 | A1 | OK | 08:00-20:00 S×50 |
| SD-PW-02 | D1 | F1 | I3 | H3 | L1 | O4 | A3 | OK | 09:00-14:00 SALA-1 |
| SD-PW-03 | D1 | F2 | I3 | H6 | L2 | O2 | A4 | DATOS | 09:00-14:00 SALA-1 |
| SD-PW-04 | D2 | F1 | I1 | H1 | L1 | O3 | A4 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-05 | D1 | F1 | I1 | H1 | L2 | O4 | A5 | OK | 08:00-20:00 SALA-1 |
| SD-PW-06 | D2 | F2 | I3 | H3 | L6 | O5 | A5 | OK | 09:00-14:00 S×50 |
| SD-PW-07 | D2 | F1 | I1 | H6 | L2 | O5 | A3 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-08 | D2 | F2 | I3 | H6 | L6 | O4 | A6 | DATOS | 09:00-14:00 SALA-1 |
| SD-PW-09 | D1 | F1 | I1 | H3 | L6 | O4 | A4 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-10 | D1 | F1 | I3 | H6 | L1 | O5 | A1 | DATOS | - |
| SD-PW-11 | D1 | F2 | I1 | H3 | L2 | O1 | A1 | OK | 08:00-14:00 SALA-1 |
| SD-PW-12 | D2 | F2 | I3 | H1 | L1 | O5 | A4 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-13 | D1 | F2 | I3 | H1 | L2 | O5 | A2 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-14 | D1 | F1 | I3 | H3 | L1 | O4 | A1 | OK | 09:00-14:00 SALA-1 |
| SD-PW-15 | D2 | F1 | I1 | H1 | L1 | O1 | A6 | OK | 08:00-20:00 SALA-1 |
| SD-PW-16 | D2 | F1 | I1 | H3 | L6 | O4 | A2 | OK | 08:00-14:00 S×50 |
| SD-PW-17 | D2 | F2 | I3 | H1 | L6 | O1 | A3 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-18 | D2 | F1 | I3 | H3 | L1 | O2 | A3 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-19 | D1 | F2 | I3 | H6 | L2 | O3 | A2 | DATOS | 09:00-14:00 SALA-1 |
| SD-PW-20 | D1 | F2 | I1 | H1 | L1 | O2 | A2 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-21 | D2 | F2 | I3 | H3 | L6 | O3 | A1 | OK | 09:00-14:00 S×50 |
| SD-PW-22 | D1 | F1 | I1 | H6 | L1 | O3 | A5 | OK | 08:00-08:30 SALA-1 |
| SD-PW-23 | D2 | F1 | I3 | H6 | L1 | O1 | A5 | DATOS | 09:00-14:00 SALA-1 |
| SD-PW-24 | D1 | F2 | I1 | H3 | L2 | O3 | A6 | OK | 08:00-14:00 SALA-1 |
| SD-PW-25 | D1 | F1 | I1 | H3 | L1 | O5 | A6 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-26 | D2 | F1 | I1 | H3 | L2 | O1 | A2 | OK | 08:00-14:00 SALA-1 |
| SD-PW-27 | D1 | F2 | I3 | H3 | L1 | O3 | A3 | OK | 09:00-14:00 SALA-1 |
| SD-PW-28 | D1 | F1 | I3 | H1 | L1 | O2 | A6 | CONFLICTO | 09:00-14:00 SALA-1 |
| SD-PW-29 | D2 | F1 | I1 | H6 | L1 | O2 | A5 | OK | 08:00-08:30 SALA-1 |
| SD-PW-30 | D2 | F1 | I1 | H6 | L1 | O1 | A4 | CONFLICTO | 09:00-14:00 SALA-1 |

### 7.2 HA

21 casos generados con PICT (`pict CdU28-HA.pict.txt /r:2028`) sobre P × Q × R × U con Q1 y Q2 (los datos no válidos Q3-Q5 no envían nada y ya están en each use), frente a 210.

| ID | P | Q | R | U | Resultado | Petición |
|---|---|---|---|---|---|---|
| HA-PW-01 | P2 | Q1 | R2 | U2 | COMUNICACION | - |
| HA-PW-02 | P2 | Q2 | R1 | U1 | CORRECTO | RUTA |
| HA-PW-03 | P3 | Q1 | R4 | U1 | COMUNICACION | RUTA |
| HA-PW-04 | P3 | Q2 | R1 | U2 | COMUNICACION | - |
| HA-PW-05 | P2 | Q1 | R5 | U2 | COMUNICACION | - |
| HA-PW-06 | P1 | Q2 | R2 | U1 | RECHAZO | RUTA |
| HA-PW-07 | P2 | Q1 | R6 | U1 | INTERRUMPIDA | RUTA |
| HA-PW-08 | P3 | Q1 | R2 | U1 | RECHAZO | RUTA |
| HA-PW-09 | P1 | Q2 | R5 | U2 | COMUNICACION | - |
| HA-PW-10 | P1 | Q1 | R3 | U2 | COMUNICACION | - |
| HA-PW-11 | P1 | Q2 | R6 | U2 | COMUNICACION | - |
| HA-PW-12 | P1 | Q2 | R7 | U1 | CORRECTO_CITA | RUTA |
| HA-PW-13 | P3 | Q2 | R5 | U1 | COMUNICACION | RUTA |
| HA-PW-14 | P2 | Q1 | R7 | U2 | COMUNICACION | - |
| HA-PW-15 | P1 | Q1 | R1 | U2 | COMUNICACION | - |
| HA-PW-16 | P3 | Q2 | R3 | U1 | COMUNICACION | RUTA |
| HA-PW-17 | P3 | Q2 | R7 | U1 | CORRECTO_CITA | RUTA |
| HA-PW-18 | P2 | Q2 | R4 | U2 | COMUNICACION | - |
| HA-PW-19 | P1 | Q1 | R4 | U1 | COMUNICACION | RUTA |
| HA-PW-20 | P2 | Q1 | R3 | U2 | COMUNICACION | - |
| HA-PW-21 | P3 | Q2 | R6 | U2 | COMUNICACION | - |

### 7.3 Comprobación con PICT

Los modelos y las semillas están en `docs/testing/CdU28-SD.pict.txt` / `CdU28-SD.semilla.txt` y `CdU28-HA.pict.txt` / `CdU28-HA.semilla.txt`. Con la misma semilla PICT vuelve a dar exactamente las mismas filas que los CSV de `src/test/resources/cdu28/`.

## 8. Cobertura de decisiones

Cada decisión toma los valores verdadero y falso en al menos un caso:

| Decisión | V | F |
|---|---|---|
| d1 DNI null o en blanco | SD-MC-01, SD-MC-02 | SD-MC-03 |
| d2 no es médico | SD-DC-01, SQ-EU-05, SX-EU-04 | SD-MC-03 |
| d3 fecha null | SD-EU-04, SX-EU-05 | SD-EU-01 |
| d4 fecha anterior a hoy | SD-VL-16, SX-EU-06 | SD-VL-17 (hoy), SD-VL-18 |
| d5 alguna hora null | SD-MC-04, SD-MC-05 | SD-MC-03 |
| d6 inicio no anterior a fin | SD-VL-08, SD-VL-09, SD-DC-02 | SD-VL-07 |
| d7 fuera de horario | SD-MC-06, SD-MC-07, SD-VL-01, SD-VL-06 | SD-MC-08 |
| d8 fuera de tramo | SD-MC-09, SD-MC-10, SD-VL-03, SD-VL-11 | SD-VL-02 |
| d9 sala null o en blanco | SD-MC-11, SD-MC-12 | SD-MC-03 |
| d10 sala de más de 50 | SD-VL-14 | SD-VL-13, SD-VL-15 |
| d11 otro médico y se solapa | SD-MC-13 | SD-MC-14, SD-MC-15, SD-DC-05 |
| d12 tenía agenda anterior | SD-DC-03, SD-DC-04 | SD-MC-03 |
| d13 deja fuera citas activas | SD-VL-20, SD-VL-22, SD-DC-06 | SD-VL-19, SD-DC-04, SD-DC-07 |
| d14 fecha null al consultar | SQ-EU-06 | SQ-EU-01 |
| d15, d16 cita cancelada / fuera de la agenda | SQ-DC-01 (C-1000 / C-0830, C-1345, C-SALA2, C-OTRO) | SQ-DC-01 (C-0900, C-1330) |
| d17 citas activas al cerrar | SX-DC-01, SX-DC-02 | SX-DC-03, SX-DC-04, SX-DC-05 |
| d18 contiene | AC-VL-02, AC-VL-05 | AC-VL-01, AC-VL-06, AC-MC-01..06 |
| d19 se solapa | AS-VL-02, AS-MC-01 | AS-VL-01, AS-MC-02 |
| d20 datos null en el controlador | CA-DC-01 | CA-EU-08 |
| d21 día incompleto en el cliente | KC-MC-01, KC-MC-02, KX-MC-01 | KC-EU-01 |
| d22 confirma el cierre | KX-EU-01 | KX-DC-01 |
| d23 resultado correcto | KC-EU-01, KX-EU-01 | KC-EU-02, KX-EU-02 |
| d24 datos de la vista null | KG-DC-01 | KG-EU-01 |
| d25 falta DNI, fecha o datos | HA-EU-03, 04, 05 | HA-EU-01 |
| d26 cuerpo null | HA-EU-08 | HA-EU-01 |
| d27 algún campo vacío en la ventana | VD-MC-01..05 | VD-EU-01 |

## 9. MC/DC

Para cada decisión con varias condiciones, cada condición cambia el resultado por sí sola (con `||` y `&&` en cortocircuito, como en Java).

| Decisión | Caso | Condiciones | Resultado |
|---|---|---|---|
| d1 `A ∥ B` (A: DNI null; B: en blanco) | SD-MC-01 · SD-MC-02 · SD-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d5 `A ∥ B` (A: inicio null; B: fin null) | SD-MC-04 · SD-MC-05 · SD-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d7 `A ∥ B` (A: inicio < 08:00; B: fin > 20:00) | SD-MC-06 · SD-MC-07 · SD-MC-08 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d8 `A ∥ B` (A: inicio fuera de tramo; B: fin) | SD-MC-09 · SD-MC-10 · SD-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d9 `A ∥ B` (A: sala null; B: en blanco) | SD-MC-11 · SD-MC-12 · SD-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d11 `A && B` (A: otro médico; B: se solapa) | SD-MC-13 · SD-MC-14 · SD-DC-05 | A=V, B=V · A=V, B=F · A=F | V · F · F |
| d19 5 condiciones (no null, día, sala, `ini < otra.fin`, `otra.ini < fin`) | AS-MC-01 (todas V) · AS-MC-06 · AS-MC-02 · AS-MC-03 · AS-VL-01 · AS-VL-03 | cada una F por separado | V · F · F · F · F · F |
| d18 `contiene` (null, fecha, sala, día, sala igual, inicio ≥, fin ≤) | AC-VL-02 (todas V) · AC-MC-04 · AC-MC-05 · AC-MC-06 · AC-MC-01 · AC-MC-02 · AC-VL-01 · AC-VL-06 | cada una F por separado | V · F · F · F · F · F · F · F |
| d21 `A ∥ B` (A: DNI vacío; B: fecha null) | KC-MC-01 · KC-MC-02 · KC-EU-01 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d27 5 condiciones `∥` | VD-MC-01..05 · VD-EU-01 | cada una V por separado · todas F | V · F |

## 10. Comentario final

### Cuántos casos salen

| Unidad | EU | PW | VL | DC/MC | Otros | Total |
|---|---|---|---|---|---|---|
| SD | 7 | 30 | 22 | 22 | | 81 |
| SQ, SX, SC | 15 | | | 6 | 5 (SC) | 26 |
| AC, AS | | | 10 | 13 | | 23 (+ simetría) |
| CA, CC | 11 | | 18 | 1 | 1 (CC) | 31 |
| HA, HK | 11 | 21 | | | 4 (HK) | 36 |
| KC, KG, KX, KK | 12 | | | 8 | 2 (KK) | 22 |
| VF, VD, VM, VB | 3 | | 9 | 5 | | 17 |
| **Total** | | | | | | **236** |

Más los 4 de `RutasAgendaMedicoTest` (extremo a extremo). Frente a los más de 272.000 del producto cartesiano de SD, el pairwise con los valores válidos y el each use con todos dejan 37 casos de SD que cubren todos los pares de valores válidos y todos los valores.

### Qué cobertura se alcanza

Cobertura de decisiones y MC/DC del apartado 8 y 9 en todas las unidades. La cobertura de instrucciones y ramas medida con JaCoCo está en el anexo C.

### Cómo ha influido la implementación

- La regla de «tocarse no es solaparse» (`<` estricto) y la de que la cita tiene que acabar dentro de la franja salen directamente de los valores límite (AS-VL-01, AC-VL-05, SD-VL-19 y SD-VL-20).
- El pairwise se hace solo con valores válidos por lo explicado en 7.1; es la lección del CdU27, donde 63 casos pairwise acababan casi todos en `DATOS`.
- `contiene` compara el fin de la cita como fecha y hora (no solo hora) para que una cita a las 23:45 no «dé la vuelta» al día (AC-CJ-01).

## 11. Suposiciones

- Un médico tiene como mucho una agenda por día y en una sala (D-021).
- Las horas de la agenda van en tramos de la duración de una cita (30 min), dentro del horario del servicio del CdU26 (08:00-20:00).
- Las citas no guardan el médico: una cita «es de la agenda» si es de su sala y cae dentro de su franja.
- Las agendas se guardan en memoria, como las cancelaciones del CdU27 (no hay tabla en `schema.sql`).

## Anexo A. Posibles fallos y temas pendientes

| Id | Descripción | Estado |
|---|---|---|
| PX-1 | Dos administrativos guardan a la vez agendas solapadas de la misma sala: la comprobación y el guardado no son atómicos. Con un solo servidor en memoria es muy improbable. | Pendiente de decisión del equipo (no se prueba: no es determinista) |
| PX-2 | Las agendas se pierden al reiniciar el servidor (solo en memoria). | Pendiente de decisión del equipo (tabla `agenda_medico` en `schema.sql`) |
| PX-3 | El CdU25 (asignar cita) y el CdU26 (reprogramar) no comprueban que la sala tenga agenda a esa hora. | Pendiente: se verá en el CdU31 (huecos de agenda) |

## Anexo B. Implementación (fase 2)

Las clases de prueba del apartado 2 implementan todos los casos con `@Nested` por técnica, `@ParameterizedTest` con `@CsvSource` o `@CsvFileSource` y `@DisplayName` con el identificador. Los CSV de SD y HA (`sd-eachuse.csv`, `sd-pairwise.csv`, `ha-pairwise.csv`) los genera el oráculo a partir de las tablas 6.1, 7.1 y 7.2.

## Anexo C. Resultados de la ejecución

### C.1 Primera ejecución

- **Arnés local (sin Maven, 04/12):** servidor 161 casos correctos y 0 fallidos (SD, SQ, SX, SC, AC, AS, CA, CC); cliente 58 correctos y 0 fallidos (HA, HK, KC, KG, KX, KK). La ventana y las rutas necesitan JavaFX y Javalin y no se pudieron ejecutar aquí.
- **`mvn clean verify` (04/12, 19:25):** BUILD FAILURE en el servidor: 2964 tests, **1 fallo**:

| Id | Prueba | Qué pasó | Causa | Corrección |
|---|---|---|---|---|
| PF-1 | `RutasAgendaMedicoTest.guardarYConsultarDevuelven200ConLaCita` | La respuesta de `GET` no contenía `"horaInicio":"09:00"` | El servidor serializa `LocalTime` con Jackson en formato ISO completo, `"09:00:00"`. El fallo estaba en el oráculo de la prueba, no en el código: el cliente lee bien las dos formas (`LocalTime` acepta `09:00` y `09:00:00`), como comprueban HA-EU-01 y HA-EU-11. | La prueba espera `"horaInicio":"09:00:00"`. |

No se encontró ningún fallo en el código de producción del CdU28.

### C.2 Segunda ejecución: `mvn clean verify` y cobertura (JaCoCo)

`mvn clean verify` (04/12, 19:28) → **BUILD SUCCESS**.

| Módulo | Tests | Fallos | Omitidos | Instrucciones | Ramas |
|---|---|---|---|---|---|
| servidor 0.22.0-SNAPSHOT | 2964 | 0 | 17 (`@Disabled` de otros casos de uso) | 90 % (1.220 sin cubrir de 12.774) | 81 % (173 de 945) |
| cliente 0.22.0-SNAPSHOT | 2234 | 0 | 0 | 87 % (1.905 de 15.627) | 88 % (88 de 750) |

Paquetes donde está el CdU28: servidor `cita` 95 % / 89 % y `controlador` 94 % / 90 %; cliente `cita` 95 % / 84 %, `controlador` 99 % / 99 % y `vista` 87 % / 78 %. Se cumplen todas las reglas de cobertura de JaCoCo del proyecto (`comprobar` y `comprobar-cdu22`).

### C.3 Regresión

Con el CdU28 integrado pasan también todas las pruebas de los casos de uso anteriores (CdU1-CdU27): el único cambio en código existente es el registro de las rutas en `Servidor` y el botón en `AplicacionCliente`.
