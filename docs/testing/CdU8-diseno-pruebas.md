# CdU8 · Comunicar incidencia: diseño de las pruebas

Requisito: RF-05, el paciente comunica incidencias.
Responsable: Lucas Cano · Iteración 5 · Issues #169 (#170 servidor, #171 cliente).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU27-diseno-pruebas.md` y `CdU28-diseno-pruebas.md`. Todos los DNI son ficticios (RGPD).

**Contexto.** El CdU8 permite al paciente comunicar una incidencia (tipo, descripción y, si quiere, la cita a la que se refiere) y ver las que ha comunicado (D-023). Reutiliza los pacientes del CdU22 (`PacienteRepositorio`), `PacienteNoEncontradoException` del CdU23, las citas del CdU25 (`CitaRepositorio.buscarPorId`) y `CitaNoEncontradaException` del CdU27, con la misma regla del CdU2 y el CdU4: una cita de otro paciente se trata como si no existiera.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D2`, `X3`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades del servidor: `SI` `comunicarIncidencia`, `SL` `consultarIncidencias`, `SC` constructores del servicio, `CI` controlador, `CK` su constructor, `RI` rutas (integración). Unidades del cliente: `HI` cliente HTTP, `HK` sus constructores, `KI` `comunicarIncidencia` y `KL` `consultarIncidencias` del controlador, `KK` su constructor, `VD` `obtenerDatos`, `VM` `mostrarIncidencias`/`limpiarFormulario` y `VB` botones de la ventana. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `VL` valores límite, `CJ` conjetura de errores.
- `␣` es un espacio y `⇥` un tabulador. `x×500` es la letra x repetida 500 veces.
- Paciente registrado: `12345678Z` (su cita `CITA-1`). Otro paciente registrado: `00000001R` (su cita `CITA-2`). Reloj fijo: 15/03/2027 10:00.

---

## 1. Pseudocódigo

### 1.1 `ServicioIncidenciasImpl` (servidor)

```
constructor(incidencias, pacientes, citas)  -> constructor(..., reloj del sistema)
constructor(incidencias, pacientes, citas, reloj): si alguno es null -> NullPointerException

comunicarIncidencia(dni, tipo, descripcion, idCita)
    d1: si dni es null O está en blanco -> DatosIncidenciaInvalidos
    dni <- dni sin espacios y en mayúsculas
    d2: si tipo es null O está en blanco -> DatosIncidenciaInvalidos
    d3: si tipo (sin espacios, en mayúsculas) no es CITA, PRUEBA, ATENCION ni OTRA -> DatosIncidenciaInvalidos
    d4: si descripcion es null O está en blanco -> DatosIncidenciaInvalidos
    d5: si longitud(descripcion sin espacios en los extremos) > 500 -> DatosIncidenciaInvalidos
    cita <- (idCita null o en blanco) ? null : idCita sin espacios
    d6: si tipo = CITA Y cita es null -> DatosIncidenciaInvalidos
    d7: si el paciente no existe -> PacienteNoEncontrado
    d8: si cita no es null:
        d9: si la cita no existe O es de otro paciente -> CitaNoEncontrada
    guardar (nuevoId, dni, tipo, descripcion, cita, ahora, ABIERTA) y devolverla

consultarIncidencias(dni)
    d1 y d7 como arriba
    devolver las incidencias del paciente de la más reciente a la más antigua
```

### 1.2 `ControladorIncidencias` (servidor) y `RutasIncidencias`

```
comunicarIncidencia(dni, datos) / consultarIncidencias(dni)
    intentar
        (comunicar) d10: si datos es null -> DatosIncidenciaInvalidos
        llamar al servicio; devolver (200, correcto, mensaje, incidencias)
        (consultar) d11: mensaje "No ha comunicado ninguna incidencia." si la lista está vacía
    DatosIncidenciaInvalidos -> 400 · PacienteNoEncontrado o CitaNoEncontrada -> 404
    cualquier otra RuntimeException -> 500 con ERROR_INTERNO
Rutas: POST y GET /pacientes/{dniPaciente}/incidencias; un cuerpo que no es JSON -> 400
```

### 1.3 `ClienteIncidenciasHttp`, `ControladorComunicarIncidenciaImpl` y `VentanaComunicarIncidencia` (cliente)

```
Cliente HTTP:
    d12: si (comunicar) datos es null O dni es null -> IllegalArgumentException (no se envía nada)
    POST con {"tipo","descripcion"} y "idCita" solo si no está en blanco; GET sin cuerpo
    URL sin esquema -> ErrorComunicacion (no se envía nada)
    d13: cuerpo null -> ErrorComunicacion · IOException -> ErrorComunicacion
    InterruptedException -> se marca el hilo y ErrorComunicacion
Controlador:
    comunicar: d14: datos de la vista null -> mostrarError(DATOS_INCOMPLETOS)
               correcto -> limpiarFormulario y mostrarExito · rechazo -> mostrarError
    consultar: d15: DNI null O en blanco -> mostrarError(SIN_DNI)
               correcto -> mostrarIncidencias · rechazo -> mostrarIncidencias(vacía) y mostrarError
    fallo de comunicación o resultado null -> mostrarError(SIN_CONEXION)
Ventana:
    obtenerDatos: d16: DNI vacío O tipo vacío O descripción vacía -> null; cita vacía -> null en idCita
```

## 2. Unidades de prueba

| Unidad | Método | Clase de prueba |
|---|---|---|
| SI, SL, SC | `ServicioIncidenciasImpl` | `ServicioIncidenciasImplCdU8Test` |
| CI, CK | `ControladorIncidencias` | `ControladorIncidenciasCdU8Test` |
| RI | `RutasIncidencias` (integración) | `RutasIncidenciasCdU8Test` |
| HI, HK | `ClienteIncidenciasHttp` | `ClienteIncidenciasHttpCdU8Test` |
| KI, KL, KK | `ControladorComunicarIncidenciaImpl` | `ControladorComunicarIncidenciaImplCdU8Test` |
| VD, VM, VB | `VentanaComunicarIncidencia` | `VentanaComunicarIncidenciaCdU8Test` |

### Exclusiones justificadas

- `IncidenciaRepositorioEnMemoria`, `Incidencia`, `TipoIncidencia`, `EstadoIncidencia`, `DatosIncidencia`, `ResultadoIncidencias` y las excepciones: no tienen decisiones; se ejercitan a través de SI, SL, CI y HI (por ejemplo, los códigos `INC-1`, `INC-2` en SI-DC-06).
- Los diálogos de la ventana (`mostrarExito`, `mostrarError`) bloquean hasta que alguien los cierra; se sustituyen por una vista falsa en KI y KL.

## 3. Variables que influyen en cada método

| Unidad | Variables |
|---|---|
| SI | DNI (D), tipo (T), descripción (X), código de la cita (C) |
| SL | DNI (D), incidencias guardadas (propias, de otro paciente, en distintos momentos) |
| CI | operación, respuesta del servicio (J), datos null |
| HI | operación (P), datos (Q), respuesta del servidor (R), URL (U) |
| KI, KL | datos/DNI de la vista (V), respuesta del cliente (R) |
| VD | texto de cada campo |

## 4. Valores de prueba

Técnicas: clases de equivalencia (CE), valores límite (VL, variante pesada) y conjetura de errores (CJ).

### 4.1 SI · `comunicarIncidencia`

| Var. | Código | Valor | Clase | Técnica |
|---|---|---|---|---|
| D | D1 | `12345678Z` (registrado) | válida | CE |
| D | D2 | `␣12345678z␣` | válida (se recorta y pasa a mayúsculas) | CJ |
| D | D3 | `null` | no válida | CE |
| D | D4 | `""` | no válida | VL (longitud 0) |
| D | D5 | `␣` | no válida | CJ |
| D | D6 | `87654321X` (formato válido, no registrado) | no válida | CE |
| T | T1 | `CITA` | válida (exige cita) | CE |
| T | T2 | `prueba` | válida (minúsculas) | CJ |
| T | T3 | `ATENCION` | válida | CE |
| T | T4 | `OTRA` | válida | CE |
| T | T5 | `null` | no válida | CE |
| T | T6 | `""` | no válida | VL |
| T | T7 | `QUEJA` | no válida (no admitido) | CE |
| T | T8 | `␣otra␣` | válida (se recorta) | CJ |
| X | X1 | `x` (1 carácter) | válida | VL (mínimo) |
| X | X2 | `x×500` | válida | VL (máximo) |
| X | X3 | `x×501` | no válida | VL (máximo + 1) |
| X | X4 | `null` | no válida | CE |
| X | X5 | `""` | no válida | VL (longitud 0) |
| X | X6 | `␣` | no válida | CJ |
| X | X7 | `x×499` | válida | VL (máximo − 1) |
| X | X8 | `␣` + `x×500` + `␣` | válida (502 con espacios, 500 sin ellos) | VL + CJ |
| C | C1 | `null` | sin cita | CE |
| C | C2 | `""` | sin cita | VL |
| C | C3 | `CITA-1` (suya) | válida | CE |
| C | C4 | `␣CITA-1␣` | válida (se recorta) | CJ |
| C | C5 | `CITA-2` (de otro paciente) | no válida | CE |
| C | C6 | `CITA-9` (no existe) | no válida | CE |

### 4.2 SL, SC y CI

- SL: D1, D2, D3, D4, D6 con una incidencia guardada; tres incidencias de dos pacientes en tres momentos distintos (orden y filtro); paciente sin incidencias.
- SC: cada dependencia (`incidencias`, `pacientes`, `citas`, `reloj`) nula por separado, y el constructor sin reloj.
- CI: respuesta del servicio J1 (correcta), J2 `DatosIncidenciaInvalidosException`, J3 `PacienteNoEncontradoException`, J4 `CitaNoEncontradaException`, J5 `IllegalStateException` (fallo del repositorio); lista vacía o con una incidencia; datos `null`.

### 4.3 HI · `ClienteIncidenciasHttp`

| Var. | Código | Valor | Técnica |
|---|---|---|---|
| P | P1 / P2 | comunicar (POST) / consultar (GET) | CE |
| Q | Q1 | `12345678Z`, CITA, `Texto`, `CITA-1` | CE |
| Q | Q2 | `12345678Z`, OTRA, `Texto`, cita `␣` (no se envía) | CJ |
| Q | Q3 | DNI `1234␣5678/Z` (espacio y barra) | CJ |
| Q | Q4 | DNI `null` | CE |
| Q | Q5 | datos `null` | CE |
| R | R1 | 200 con la incidencia | CE |
| R | R2 | 404 `{"correcto":false,...}` | CE |
| R | R3 | cuerpo `null` | CJ |
| R | R4 | 500 con cuerpo HTML | CJ |
| R | R5 | `IOException` | CE |
| R | R6 | `InterruptedException` | CE |
| R | R7 | 200 con un campo que el cliente no conoce | CJ |
| U | U1 / U2 | `http://localhost:7070/` / `localhost:7070` (sin esquema) | CE / CJ |

### 4.4 KI, KL y VD

- V: V1 datos completos y DNI `12345678Z`; V2 sin datos y DNI vacío; V3 DNI `␣␣␣`; V4 DNI `null`. R: R1 correcto, R2 rechazo, R3 `null`, R4 `ErrorComunicacionException`.
- VD: todos los campos rellenos con espacios alrededor; la cita en blanco; y el DNI, el tipo o la descripción vacíos o en blanco por separado.

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SI | 6 × 8 × 8 × 6 | 2.304 |
| HI | 2 × 5 × 7 × 2 | 140 |
| KI / KL | 2 × 4 / 4 × 4 | 8 / 16 |

## 6. Each use

### 6.1 SI

Cada valor de D, T, X y C aparece al menos una vez (fila *k* = valor *k* de cada variable, volviendo a empezar cuando se acaban). El resultado lo da el oráculo (`oraculo.py`), que aplica D-023 en el orden del pseudocódigo. Si el resultado es OK, se comprueba además lo guardado: código `INC-1`, DNI normalizado, tipo, descripción sin espacios en los extremos, cita (o `null`), fecha del reloj y estado `ABIERTA`; si no, que no se ha guardado nada.

| ID | D | T | X | C | Resultado |
|---|---|---|---|---|---|
| SI-EU-01 | D1 | T1 | X1 | C1 | DATOS |
| SI-EU-02 | D2 | T2 | X2 | C2 | OK |
| SI-EU-03 | D3 | T3 | X3 | C3 | DATOS |
| SI-EU-04 | D4 | T4 | X4 | C4 | DATOS |
| SI-EU-05 | D5 | T5 | X5 | C5 | DATOS |
| SI-EU-06 | D6 | T6 | X6 | C6 | DATOS |
| SI-EU-07 | D1 | T7 | X7 | C1 | DATOS |
| SI-EU-08 | D2 | T8 | X8 | C2 | OK |

### 6.2 SL, SC y CI

- SL-EU-01 a SL-EU-05: D1 OK, D2 OK, D3 DATOS, D4 DATOS, D6 NO_PACIENTE.
- SC-EU-01 a SC-EU-05: cada dependencia nula y el constructor sin reloj.
- CI-EU-01 a CI-EU-09: cada respuesta J1-J5 en comunicar y J1, J2, J3, J5 en consultar; CI-EU-10 comprueba el mensaje con el código y que el controlador pasa los datos al servicio sin tocarlos. CK-EU-01: sin servicio.
- RI-EU-01 a RI-EU-03 (integración con el servidor arrancado): comunicar y consultar 200; paciente o cita inexistentes 404; tipo no admitido y cuerpo mal formado 400.

### 6.3 HI

| ID | P | Q | R | U | Resultado | ¿Se envía? |
|---|---|---|---|---|---|---|
| HI-EU-01 | P1 | Q1 | R1 | U1 | CORRECTO | sí |
| HI-EU-02 | P2 | Q2 | R2 | U1 | RECHAZO | sí |
| HI-EU-03 | P1 | Q3 | R3 | U1 | COMUNICACION | sí |
| HI-EU-04 | P2 | Q4 | R4 | U1 | ARGUMENTO | no |
| HI-EU-05 | P1 | Q5 | R5 | U1 | ARGUMENTO | no |
| HI-EU-06 | P2 | Q1 | R6 | U1 | INTERRUMPIDA | sí |
| HI-EU-07 | P1 | Q2 | R7 | U2 | COMUNICACION | no |
| HI-EU-08 | P2 | Q1 | R4 | U1 | COMUNICACION | sí |
| HI-EU-09 | P1 | Q1 | R5 | U1 | COMUNICACION | sí |
| HI-EU-10 | P2 | Q1 | R7 | U1 | CORRECTO | sí |

HK-EU-01 a HK-EU-03: URL nula, cliente HTTP nulo y constructor con solo la URL.

### 6.4 KI, KL y ventana

| ID | V | R | Llamadas a la vista (en orden) |
|---|---|---|---|
| KI-EU-01 | V1 | R1 | limpiarFormulario, mostrarExito |
| KI-EU-02 | V1 | R2 | mostrarError(mensaje) |
| KI-EU-03 | V1 | R3 | mostrarError(SIN_CONEXION) |
| KI-EU-04 | V1 | R4 | mostrarError(SIN_CONEXION) |
| KL-EU-01 | V1 | R1 | mostrarIncidencias(1) |
| KL-EU-02 | V1 | R2 | mostrarIncidencias(vacía), mostrarError(mensaje) |
| KL-EU-03 | V1 | R3 | mostrarError(SIN_CONEXION) |
| KL-EU-04 | V1 | R4 | mostrarError(SIN_CONEXION) |

KK-EU-01 y KK-EU-02: vista nula y cliente nulo. Ventana: VD-EU-01 (todos los campos), VD-EU-02 (cita en blanco → `null`), VM-EU-01 (`mostrarIncidencias` llena la tabla, `null` la vacía y `limpiarFormulario` vacía descripción, cita y tipo pero mantiene el DNI) y VB-EU-01 (cada botón ejecuta su acción).

## 7. Pairwise

### 7.1 SI

30 casos generados con PICT (`pict CdU8-SI.pict.txt /r:2808`), frente a 2.304 del producto cartesiano. Como en el CdU28, solo entran los valores válidos de D, T y X (D1, D2 · T1, T2, T3, T4, T8 · X1, X2, X7, X8) y todos los de C, porque C es la variable que combina con el tipo (d6) y con el paciente (d9). Los valores no válidos ya están en each use y en el apartado 8. Resultado: 18 OK, 10 NO_CITA, 2 DATOS.

| ID | D | T | X | C | Resultado |
|---|---|---|---|---|---|
| SI-PW-01 | D2 | T4 | X7 | C6 | NO_CITA |
| SI-PW-02 | D2 | T2 | X8 | C5 | NO_CITA |
| SI-PW-03 | D1 | T2 | X1 | C2 | OK |
| SI-PW-04 | D1 | T3 | X2 | C1 | OK |
| SI-PW-05 | D2 | T1 | X1 | C1 | DATOS |
| SI-PW-06 | D2 | T4 | X2 | C2 | OK |
| SI-PW-07 | D1 | T2 | X7 | C1 | OK |
| SI-PW-08 | D1 | T3 | X8 | C6 | NO_CITA |
| SI-PW-09 | D1 | T4 | X8 | C1 | OK |
| SI-PW-10 | D1 | T4 | X1 | C5 | NO_CITA |
| SI-PW-11 | D2 | T4 | X1 | C3 | OK |
| SI-PW-12 | D1 | T2 | X2 | C6 | NO_CITA |
| SI-PW-13 | D1 | T8 | X1 | C6 | NO_CITA |
| SI-PW-14 | D1 | T2 | X2 | C3 | OK |
| SI-PW-15 | D2 | T8 | X2 | C4 | OK |
| SI-PW-16 | D1 | T8 | X8 | C2 | OK |
| SI-PW-17 | D1 | T1 | X2 | C5 | NO_CITA |
| SI-PW-18 | D1 | T2 | X7 | C4 | OK |
| SI-PW-19 | D2 | T4 | X8 | C4 | OK |
| SI-PW-20 | D2 | T3 | X1 | C4 | OK |
| SI-PW-21 | D2 | T3 | X7 | C3 | OK |
| SI-PW-22 | D1 | T8 | X7 | C5 | NO_CITA |
| SI-PW-23 | D2 | T1 | X7 | C2 | DATOS |
| SI-PW-24 | D2 | T1 | X8 | C6 | NO_CITA |
| SI-PW-25 | D1 | T1 | X2 | C4 | OK |
| SI-PW-26 | D2 | T8 | X2 | C1 | OK |
| SI-PW-27 | D1 | T3 | X1 | C2 | OK |
| SI-PW-28 | D2 | T1 | X8 | C3 | OK |
| SI-PW-29 | D1 | T3 | X2 | C5 | NO_CITA |
| SI-PW-30 | D1 | T8 | X2 | C3 | OK |

### 7.2 HI

21 casos generados con PICT (`pict CdU8-HI.pict.txt /r:2808`) sobre P × Q × R × U con Q1, Q2 y Q3 (Q4 y Q5 no envían nada y ya están en each use), frente a 140.

| ID | P | Q | R | U | Resultado | ¿Se envía? |
|---|---|---|---|---|---|---|
| HI-PW-01 | P1 | Q2 | R4 | U2 | COMUNICACION | no |
| HI-PW-02 | P2 | Q1 | R3 | U1 | COMUNICACION | sí |
| HI-PW-03 | P2 | Q1 | R1 | U2 | COMUNICACION | no |
| HI-PW-04 | P1 | Q1 | R7 | U1 | CORRECTO | sí |
| HI-PW-05 | P1 | Q3 | R6 | U2 | COMUNICACION | no |
| HI-PW-06 | P2 | Q1 | R4 | U1 | COMUNICACION | sí |
| HI-PW-07 | P2 | Q2 | R2 | U1 | RECHAZO | sí |
| HI-PW-08 | P2 | Q2 | R6 | U1 | INTERRUMPIDA | sí |
| HI-PW-09 | P2 | Q3 | R3 | U1 | COMUNICACION | sí |
| HI-PW-10 | P1 | Q1 | R2 | U2 | COMUNICACION | no |
| HI-PW-11 | P1 | Q2 | R1 | U1 | CORRECTO | sí |
| HI-PW-12 | P1 | Q3 | R4 | U1 | COMUNICACION | sí |
| HI-PW-13 | P1 | Q2 | R3 | U2 | COMUNICACION | no |
| HI-PW-14 | P2 | Q1 | R6 | U1 | INTERRUMPIDA | sí |
| HI-PW-15 | P1 | Q3 | R1 | U1 | CORRECTO | sí |
| HI-PW-16 | P2 | Q2 | R7 | U2 | COMUNICACION | no |
| HI-PW-17 | P2 | Q3 | R7 | U1 | CORRECTO | sí |
| HI-PW-18 | P1 | Q3 | R5 | U1 | COMUNICACION | sí |
| HI-PW-19 | P2 | Q3 | R2 | U2 | COMUNICACION | no |
| HI-PW-20 | P2 | Q1 | R5 | U2 | COMUNICACION | no |
| HI-PW-21 | P2 | Q2 | R5 | U2 | COMUNICACION | no |

### 7.3 Comprobación con PICT

Los modelos y las semillas están en `docs/testing/CdU8-SI.pict.txt` / `CdU8-SI.semilla.txt` y `CdU8-HI.pict.txt` / `CdU8-HI.semilla.txt`. Con la misma semilla PICT vuelve a dar las mismas filas que los CSV de `src/test/resources/cdu8/`.

## 8. Cobertura de decisiones

| Decisión | V | F |
|---|---|---|
| d1 DNI null o en blanco | SI-MC-01, SI-MC-02, SL-EU-03 | SI-MC-03 |
| d2 tipo null o en blanco | SI-MC-04, SI-MC-05 | SI-MC-03 |
| d3 tipo no admitido | SI-DC-01, SI-CJ-01 | SI-MC-03 |
| d4 descripción null o en blanco | SI-MC-06, SI-MC-07 | SI-MC-03 |
| d5 descripción de más de 500 | SI-VL-03 | SI-VL-01, SI-VL-02, SI-VL-04 |
| d6 tipo CITA sin cita | SI-MC-08, SI-CJ-02 | SI-MC-09, SI-MC-10 |
| d7 paciente no registrado | SI-DC-02, SL-EU-05 | SI-MC-03 |
| d8 se indica cita | SI-DC-03, SI-DC-04 | SI-MC-03 |
| d9 cita inexistente o de otro | SI-DC-04, SI-DC-05 | SI-DC-03 |
| d10 datos null en el controlador | CI-DC-03 | CI-EU-01 |
| d11 lista vacía | CI-DC-01 | CI-DC-02 |
| d12 faltan datos o DNI en el cliente HTTP | HI-EU-04, HI-EU-05 | HI-EU-01 |
| d13 cuerpo null | HI-EU-03 | HI-EU-01 |
| d14 la vista no da datos | KI-DC-01 | KI-EU-01 |
| d15 sin DNI al consultar | KL-MC-01, KL-MC-02, KL-MC-03 | KL-EU-01 |
| d16 algún campo obligatorio vacío | VD-MC-01..03 | VD-EU-01, VD-EU-02 |

## 9. MC/DC

| Decisión | Caso | Condiciones | Resultado |
|---|---|---|---|
| d1 `A ∥ B` (A: DNI null; B: en blanco) | SI-MC-01 · SI-MC-02 · SI-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d2 `A ∥ B` (A: tipo null; B: en blanco) | SI-MC-04 · SI-MC-05 · SI-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d4 `A ∥ B` (A: descripción null; B: en blanco) | SI-MC-06 · SI-MC-07 · SI-MC-03 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d6 `A && B` (A: tipo CITA; B: sin cita) | SI-MC-08 · SI-MC-09 · SI-MC-10 | A=V, B=V · A=V, B=F · A=F, B=V | V · F · F |
| d15 `A ∥ B` (A: DNI null; B: en blanco) | KL-MC-01 · KL-MC-02 · KL-EU-01 | A=V · A=F, B=V · A=F, B=F | V · V · F |
| d16 3 condiciones `∥` | VD-MC-01 · VD-MC-02 · VD-MC-03 · VD-EU-01 | cada una V por separado · todas F | V · V · V · F |

## 10. Comentario final

| Unidad | EU | PW | VL | DC/MC/CJ | Otros | Total |
|---|---|---|---|---|---|---|
| SI | 8 | 30 | 4 | 18 | | 60 |
| SL, SC | 5 | | | 2 | 5 (SC) | 12 |
| CI, CK | 10 | | | 3 | 1 (CK) | 14 |
| HI, HK | 10 | 21 | | | 3 (HK) | 34 |
| KI, KL, KK | 8 | | | 4 | 2 (KK) | 14 |
| VD, VM, VB | 4 | | | 3 | | 7 |
| **Total** | | | | | | **141** |

Más los 3 de `RutasIncidenciasCdU8Test` (integración). Se alcanza cobertura de decisiones y MC/DC (apartados 8 y 9); la de instrucciones y ramas medida con JaCoCo está en el anexo C.

**Cómo ha influido la implementación:** el orden de las comprobaciones (primero todos los datos, después el paciente y la cita) sale de la conjetura de errores SI-CJ-01 y SI-CJ-02: así no se revela si un DNI está registrado a quien manda datos incompletos, igual que en el CdU4. El pairwise se hace con los valores válidos por la lección del CdU27, como en el CdU28.

## 11. Suposiciones

- El paciente se identifica por su DNI, como en el resto de casos de uso del paciente (no hay inicio de sesión).
- Una incidencia solo puede referirse a una cita del propio paciente; las de tipo CITA la exigen.
- Las incidencias se guardan en memoria, como las cancelaciones del CdU27 y las agendas del CdU28.

## Anexo A. Posibles fallos y temas pendientes

| Id | Descripción | Estado |
|---|---|---|
| PX-1 | Las incidencias se pierden al reiniciar el servidor (solo en memoria). | Pendiente de decisión del equipo (tabla `incidencia` en `schema.sql`) |
| PX-2 | Nadie puede todavía revisar ni cerrar una incidencia: siempre queda `ABIERTA`. | Pendiente: caso de uso del personal del servicio (fuera del CdU8) |

## Anexo B. Implementación (fase 2)

Las clases de prueba del apartado 2 implementan todos los casos con `@Nested` por técnica, `@ParameterizedTest` con `@CsvSource` o `@CsvFileSource` y `@DisplayName` con el identificador. Los CSV de SI y HI (`si-eachuse.csv`, `si-pairwise.csv`, `hi-pairwise.csv`) los genera el oráculo a partir de las tablas 6.1, 7.1 y 7.2.

## Anexo C. Resultados de la ejecución

### C.1 Primera ejecución

Con el arnés local (sin Maven, 06/12): servidor 86 casos correctos y 0 fallidos (SI, SL, SC, CI, CK); cliente 48 correctos y 0 fallidos (HI, HK, KI, KL, KK). La ventana y las rutas necesitan JavaFX y Javalin y se ejecutan con `mvn verify` (C.2).

### C.2 `mvn clean verify` y cobertura (JaCoCo)

`mvn clean verify` (06/12, 22:33) → **BUILD SUCCESS**, sin fallos en servidor ni cliente (servidor y cliente 0.26.0-SNAPSHOT). No ha salido ningún fallo en el código del CdU8.

| Módulo | Paquete `incidencia` (CdU8): instrucciones / ramas | Proyecto completo: instrucciones / ramas |
|---|---|---|
| servidor | **99 % / 96 %** (1 instrucción sin cubrir de 68 líneas) | 78 % (3.266 sin cubrir de 15.375) / 73 % (298 de 1.124) |
| cliente | **96 % / 85 %** | 86 % (2.666 de 19.267) / 85 % (131 de 932) |

`ControladorIncidencias` y `RutasIncidencias` están en el paquete `controlador` del servidor y `ControladorComunicarIncidenciaImpl` en el del cliente (95 % / 94 %). La cobertura total del servidor baja respecto a la iteración 4 (90 %) porque el equipo eliminó los tests antiguos sin `CdU` en el nombre (commit «Eliminar Test Antiguos»), no por el CdU8.

### C.3 Regresión

Con el CdU8 integrado pasan también todas las pruebas de los demás casos de uso: el único cambio en código existente es el registro de las rutas en `Servidor` y el botón en `AplicacionCliente`.
