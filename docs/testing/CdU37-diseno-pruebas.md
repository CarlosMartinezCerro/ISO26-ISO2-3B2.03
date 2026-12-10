# CdU37 · Registrar admisión: diseño de las pruebas

Requisito: RF-27, el sistema se integra con otros sistemas hospitalarios (aquí, el sistema de admisión).
Responsable: Lucas Cano · Iteración 7 · Issues #PADRE (#SERVIDOR servidor, #CLIENTE cliente).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU31-diseno-pruebas.md` y `CdU8-diseno-pruebas.md`. Todos los DNI son ficticios (RGPD).

**Contexto.** Cuando un paciente llega al servicio para hacerse la prueba, el personal administrativo registra su **admisión**: indica el código de la cita y el DNI del paciente, el sistema lo comunica al **sistema de admisión del hospital** (RF-27), que devuelve un número de episodio, y la admisión queda guardada. También se pueden consultar las admisiones de un día (D-030).

Reutiliza los pacientes del CdU22 (`PacienteRepositorio`, `PacienteNoEncontradoException`), las citas del CdU25 (`CitaRepositorio`, `CitaNoEncontradaException`, `EstadoCita`), la regla de privacidad del CdU2, CdU4 y CdU8 (una cita de otro paciente se trata como si no existiera), el paquete `sistemasexternos` de los sistemas hospitalarios (como `HistorialClinico`) y el patrón del PACS simulado del CdU17. La admisión **no cambia el estado de la cita**, así que el CdU20 sigue funcionando igual.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`C2`, `E3`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades del servidor: `SA` `registrarAdmision`, `SQ` `consultarAdmisiones`, `SC` constructores del servicio, `AR` repositorio en memoria, `SS` sistema de admisión simulado, `CA` controlador (y `CA-CO` su constructor), `RA` rutas (integración). Unidades del cliente: `HA` cliente HTTP (y `HA-CO` sus constructores), `KR` `registrarAdmision` y `KQ` `consultarAdmisiones` del controlador, `KK` sin conexión, `KC` su constructor, `VF` campos, `VM` mostrar/limpiar y `VB` botones de la ventana. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `VL` valores límite, `CE` conjetura de errores.
- Paciente registrado: `12345678Z`; otro paciente registrado: `11111111H`. Reloj fijo: 15/03/2027 09:30 (HOY). Cita de prueba `CITA-1`, de `12345678Z`, a las 10:00 en SALA-1.

---

## 1. Pseudocódigo

### 1.1 `ServicioAdmisionImpl` (servidor)

```
constructor(citas, pacientes, admisiones, sistema)  -> constructor(..., reloj del sistema)
constructor(citas, pacientes, admisiones, sistema, reloj): si alguno es null -> NullPointerException

registrarAdmision(idCita, dni)
    d1: si idCita es null O está en blanco -> DatosAdmisionInvalidos
    d2: si dni es null O está en blanco -> DatosAdmisionInvalidos
    idCita <- sin espacios; dni <- sin espacios y en mayúsculas
    d3: si no existe el paciente -> PacienteNoEncontrado
    d4: si no existe la cita O su DNI (sin espacios, sin distinguir mayúsculas) no es dni -> CitaNoEncontrada
    d5: si NO (estado = ASIGNADA O estado = CONFIRMADA) -> CitaNoAdmisible
    d6: si día de la cita != hoy -> CitaNoAdmisible
    d7: si la cita ya tiene admisión -> AdmisionYaRegistrada
    episodio <- sistema.registrar(admisión sin episodio)
    d8: si el sistema lanza una excepción -> SistemaAdmisionNoDisponible (sin guardar nada)
    d9: si episodio es null O está en blanco -> SistemaAdmisionNoDisponible
    d10: si guardarSiNoExiste(admisión con episodio recortado) da false -> AdmisionYaRegistrada
    devolver la admisión

consultarAdmisiones(fecha)
    d11: si fecha es null -> DatosAdmisionInvalidos
    devolver las admisiones de citas de ese día, por hora de la cita y, a la misma hora, por código
```

### 1.2 `ControladorAdmisiones` (servidor)

```
registrarAdmision(datos): si datos es null -> 400; si no, servicio.registrarAdmision -> 200
consultarAdmisiones(texto): si texto vacío o no es aaaa-mm-dd válido -> 400; si no -> 200
DatosAdmisionInvalidos -> 400 · PacienteNoEncontrado, CitaNoEncontrada -> 404
CitaNoAdmisible, AdmisionYaRegistrada -> 409 · SistemaAdmisionNoDisponible -> 503
cualquier otra RuntimeException -> 500 con un mensaje genérico
```

### 1.3 `ControladorRegistrarAdmisionImpl` (cliente)

```
registrarAdmision()
    d1: si cita vacía O dni vacío -> error «Indique el código de la cita y el DNI del paciente.»
    resultado <- cliente.registrarAdmision(cita, dni); sin conexión o null -> error de conexión
    d2: si no es correcto -> error con el mensaje del servidor (no se limpian los campos)
    limpiar formulario y mostrar éxito
    d3: si trae admisión -> consultar las admisiones de ese día sin avisar de errores y mostrarlas

consultarAdmisiones()
    d4: si fecha null -> error «Indique una fecha válida (dd/mm/aaaa).»
    resultado <- cliente.consultarAdmisiones(fecha); sin conexión o null -> error de conexión
    d5: si es correcto -> mostrar las admisiones; si no -> error con el mensaje del servidor
```

---

## 2. Clases de equivalencia

| Variable | Válidas | No válidas |
|---|---|---|
| Código de cita | existe y es del paciente (con o sin espacios alrededor) | null, vacío, solo espacios; no existe; es de otro paciente; en minúsculas (los códigos distinguen mayúsculas, como en el resto de casos de uso) |
| DNI | paciente dado de alta (con espacios o en minúsculas se normaliza) | null, vacío, solo espacios; no dado de alta |
| Estado de la cita | ASIGNADA, CONFIRMADA | REALIZADA, CANCELADA |
| Día de la cita | hoy | antes de hoy, después de hoy |
| Admisión previa | ninguna | ya registrada |
| Sistema de admisión | devuelve un número | no disponible, devuelve vacío o null, error imprevisto |
| Fecha de la consulta | aaaa-mm-dd que existe | null, vacía, otro formato, 29/02 de año no bisiesto |

---

## 3. Valores límite

- **Día de la cita (SA-VL):** cita a las 00:00 y a las 23:59 de hoy, con el reloj a las 00:00 y a las 23:59 → admitida; cita a las 23:59 de ayer o a las 00:00 de mañana → no admisible. Llegar antes (09:00 con el reloj a las 09:30) o mucho antes (20:00) de la hora de la cita también se admite.
- **Fecha de la consulta (CA-VL):** 2027-03-15, con espacios, 2027-02-29 (no existe), 2028-02-29 (bisiesto), 15/03/2027 (formato del cliente), vacía, en blanco, null.
- **Número de admisiones en el mensaje (CA-VL, VM-VL):** 0, 1 (singular) y 2.
- **Número de episodio (SA-DC):** null, vacío, solo espacios, con espacios alrededor.

---

## 4. Valores de prueba

### 4.1 `registrarAdmision` (SA)

| Código | Valor |
|---|---|
| C1 | `CITA-1` |
| C2 | `"  CITA-1 "` |
| C3 / C4 / C5 | null / `""` / `"   "` |
| C6 | `CITA-9` (no existe) |
| C7 | `CITA-OTRO` (de `11111111H`) |
| D1 | `12345678Z` |
| D2 | `" 12345678z "` |
| D3 / D4 / D5 | null / `""` / `"  "` |
| D6 | `87654321X` (no dado de alta) |
| E1 / E2 / E3 / E4 | ASIGNADA / CONFIRMADA / REALIZADA / CANCELADA |
| F1 / F2 / F3 | hoy / ayer / mañana a las 10:00 |
| A1 / A2 | sin admisión previa / con admisión previa |
| S1 | el sistema devuelve `EP-1` |
| S2 | lanza `SistemaAdmisionNoDisponibleException` |
| S3 | devuelve `"  "` |
| S4 | lanza `IllegalStateException` |

Resultados posibles: `OK`, `DATOS`, `PACIENTE_NO_ENCONTRADO`, `CITA_NO_ENCONTRADA`, `NO_ADMISIBLE`, `YA_REGISTRADA`, `NO_DISPONIBLE`. En cada caso se comprueba además que solo se guarda la admisión cuando el resultado es `OK` y que el estado de la cita no cambia.

---

## 5. Casos de prueba del servidor

### 5.1 Each use (SA-EU, `servidor/src/test/resources/cdu37/sa-eachuse.csv`)

Un caso base válido (`C1 D1 E1 F1 A1 S1` → OK) y un caso por cada uno de los demás valores, cambiando solo esa variable: 21 casos.

| Id | C | D | E | F | A | S | Resultado |
|---|---|---|---|---|---|---|---|
| SA-EU-01 | C1 | D1 | E1 | F1 | A1 | S1 | OK |
| SA-EU-02 | C2 | D1 | E1 | F1 | A1 | S1 | OK |
| SA-EU-03 a 05 | C3, C4, C5 | D1 | E1 | F1 | A1 | S1 | DATOS |
| SA-EU-06, 07 | C6, C7 | D1 | E1 | F1 | A1 | S1 | CITA_NO_ENCONTRADA |
| SA-EU-08 | C1 | D2 | E1 | F1 | A1 | S1 | OK |
| SA-EU-09 a 11 | C1 | D3, D4, D5 | E1 | F1 | A1 | S1 | DATOS |
| SA-EU-12 | C1 | D6 | E1 | F1 | A1 | S1 | PACIENTE_NO_ENCONTRADO |
| SA-EU-13 | C1 | D1 | E2 | F1 | A1 | S1 | OK |
| SA-EU-14, 15 | C1 | D1 | E3, E4 | F1 | A1 | S1 | NO_ADMISIBLE |
| SA-EU-16, 17 | C1 | D1 | E1 | F2, F3 | A1 | S1 | NO_ADMISIBLE |
| SA-EU-18 | C1 | D1 | E1 | F1 | A2 | S1 | YA_REGISTRADA |
| SA-EU-19 a 21 | C1 | D1 | E1 | F1 | A1 | S2, S3, S4 | NO_DISPONIBLE |

### 5.2 Pairwise (SA-PW, `servidor/src/test/resources/cdu37/sa-pairwise.csv`)

Modelo `docs/testing/CdU37-SA.pict.txt` (semilla `CdU37-SA.semilla.txt`, 3737): 6 variables, 149 pares, **18 casos** que cubren todos los pares. Los valores que solo dan error de datos (C3–C5, D3–D5) y el fallo imprevisto (S4) se dejan para each use, porque enmascararían el resto de variables. El conjunto se generó con un script de todos los pares (greedy) con esa semilla y se comprobó que cubre el 100 % de los pares; con PICT se puede regenerar con `pict CdU37-SA.pict.txt /r:3737` (el orden de los casos puede cambiar, no la cobertura). El resultado esperado de cada caso sale del orden de comprobación del pseudocódigo (d1 → d9).

### 5.3 Valores límite (SA-VL)

| Id | Ahora | Cita | Resultado |
|---|---|---|---|
| SA-VL-01 | 15/03 00:00 | 15/03 00:00 | OK |
| SA-VL-02 | 15/03 23:59 | 15/03 00:00 | OK |
| SA-VL-03 | 15/03 00:00 | 15/03 23:59 | OK |
| SA-VL-04 | 15/03 23:59 | 15/03 23:59 | OK |
| SA-VL-05 | 15/03 00:00 | 14/03 23:59 | NO_ADMISIBLE |
| SA-VL-06 | 15/03 23:59 | 16/03 00:00 | NO_ADMISIBLE |
| SA-VL-07 | 15/03 09:30 | 15/03 09:00 | OK (llega tarde) |
| SA-VL-08 | 15/03 09:30 | 15/03 20:00 | OK (llega pronto) |

### 5.4 Decisiones y MC/DC

| Id | Decisión | Caso | Resultado |
|---|---|---|---|
| SA-MC-01 | d5: ASIGNADA (V, F) | E1 | OK |
| SA-MC-02 | d5: CONFIRMADA (F, V) | E2 | OK |
| SA-MC-03 | d5: (F, F) | REALIZADA | NO_ADMISIBLE |
| SA-MC-04 | d5: (F, F) | CANCELADA | NO_ADMISIBLE |
| SA-DC-01 a 03 | d9: episodio null / vacío / en blanco | | NO_DISPONIBLE |
| SA-DC-04 | d9: `" EP-7 "` | | OK, episodio `EP-7` |
| SA-DC-05 | d10: el repositorio da false (otro administrativo se adelantó) | | YA_REGISTRADA |
| SA-DC-06 | d1, d3, d6 verdaderas | | no se llama al sistema de admisión |

Las decisiones d1–d4, d6–d8 y d11 quedan cubiertas por los casos each use y pairwise (verdadero y falso).

### 5.5 Conjetura de errores (SA-CE)

| Id | Error que se busca | Esperado |
|---|---|---|
| SA-CE-01 | código de cita en minúsculas | CITA_NO_ENCONTRADA (como el resto de casos de uso) |
| SA-CE-02 | la cita guardada con el DNI en minúsculas y espacios | se admite |
| SA-CE-03 | cita sin DNI | CITA_NO_ENCONTRADA, sin `NullPointerException` |
| SA-CE-04 | admitir dos veces | la segunda YA_REGISTRADA y el sistema solo se llama una vez |
| SA-CE-05 | falla el repositorio al guardar | la excepción sale (el controlador da 500) |
| SA-CE-06 | qué se envía al sistema | cita, paciente normalizado, prueba, sala, hora de la cita y de llegada |

### 5.6 Consulta, constructores, repositorio y sistema simulado

- **SQ-EU-01** fecha null → DATOS · **SQ-VL-01** día sin admisiones → lista vacía · **SQ-EU-02** solo las del día, por hora y código.
- **SC-01 a 05** cada dependencia null → `NullPointerException` · **SC-06** el constructor sin reloj usa el del sistema.
- **AR-EU-01, 02** guardar, no duplicar, buscar por cita y por día · **AR-CE-01 a 03** el código se compara sin espacios ni mayúsculas · **AR-CE-04** buscar null · **AR-CE-05** guardar null · **AR-CE-06** ocho hilos admiten la misma cita a la vez → solo una se guarda.
- **SS-EU-01, SS-VL-01, 02** formato `EP-aaaammdd-cita` (primer y último día del año) · **SS-CE-01** null.

### 5.7 Controlador y rutas

- **CA-EU-01 a 09:** una respuesta por cada resultado del servicio (200, 400, 404 paciente, 404 cita, 409 no admisible, 409 ya registrada, 503, 500 genérico, 400 sin cuerpo). **CA-EU-10:** fallo al consultar → 500.
- **CA-VL-01 a 08:** fecha de la consulta (apartado 3). **CA-VL-09 a 11:** mensaje con 0, 1 y 2 admisiones. **CA-CO-01:** constructor.
- **RA-EU-01 a 03 (integración, servidor en un puerto libre):** registrar (200 con episodio), consultar (200), repetir (409); cita inexistente (404); consulta sin fecha (400); cuerpo que no es JSON (400).

---

## 6. Casos de prueba del cliente

- **HA-EU-01:** `POST /admisiones` con `{"idCita","dniPaciente"}` y `Content-Type: application/json`; lee la admisión aunque traiga campos nuevos. **HA-EU-02:** `GET /admisiones?fecha=2027-03-15`. **HA-EU-03 a 06:** 409, 404, 503 y 500 llegan como resultado no correcto con su mensaje (y `admisiones: null` como lista vacía).
- **HA-CE-01 a 09:** fallo de red, interrupción (el hilo queda interrumpido), cuerpo vacío, `null` o HTML, URL sin `http://` (no se envía nada), cita o DNI null, fecha null. **HA-CO-01:** constructores.
- **KR-EU-01:** registrada → limpiar, éxito, refrescar las del día. **KR-MC-01 a 05:** `vacio(cita) || vacio(dni)` (cada condición sola, ambas, null). **KR-DC-01 a 04:** rechazo (no se limpia), sin admisión en la respuesta, el refresco falla o es rechazado (no se avisa).
- **KQ-EU-01, KQ-DC-01, 02:** consultar con fecha, sin fecha y con rechazo. **KK-CE-01 a 04:** sin conexión o respuesta null al registrar y al consultar. **KC-01:** constructor.
- **VF-VL-01 a 06:** fecha dd/mm/aaaa estricta (29/02 de 2027 y 2028). **VF-EU-01:** cita y DNI recortados, la fecha empieza en hoy. **VM-VL-01 a 03:** etiqueta con 0, 1 y 2 admisiones. **VM-DC-01:** lista null. **VM-EU-01:** limpiar no borra la fecha. **VB-EU-01:** botones.

---

## 7. Fallos y temas pendientes

| Id | Descripción | Estado |
|---|---|---|
| PX-1 | Las admisiones se pierden al reiniciar el servidor (solo en memoria, como las agendas y los bloqueos) | ⏸ Pendiente del equipo |
| PX-2 | Si otro administrativo admite la misma cita mientras se espera al sistema de admisión, el hospital recibe dos avisos, aunque solo se guarda uno (el guardado es atómico) | ⏸ Pendiente: necesita anular en el sistema real |
| PX-3 | Si falla el guardado después de que el sistema de admisión haya respondido, el hospital tiene un episodio que aquí no consta | ⏸ Pendiente: necesita anular en el sistema real |

No se ha encontrado ningún fallo en el código al ejecutar las pruebas (apartado C).

---

## Anexo C. Resultados de la ejecución

**Primera ejecución (ejecutor local, sin ventana ni rutas):** servidor 106 correctas y 0 fallidas (SA, SQ, SC, AR, SS y CA); cliente 34 correctas y 0 fallidas (HA, KR, KQ, KK y KC).

**`mvn clean verify` (10/12/2026):** BUILD SUCCESS · servidor 4269 tests (0 fallos, 0 errores, 17 omitidos de otros casos de uso) · cliente 3040 tests (0 fallos, 0 errores, 0 omitidos). Se ejecutan también las 3 pruebas de rutas y las 13 de la ventana del CdU37. Las reglas de JaCoCo del servidor se cumplen; en el cliente sigue el aviso de `ControladorAltaPacienteImpl` (regla `comprobar-cdu22`), que ya estaba antes y no es del CdU37.

**JaCoCo:**

| Módulo | Instrucciones | Ramas |
|---|---|---|
| Servidor (total) | 85 % | 78 % |
| Servidor, paquete `admision` | 99 % | 96 % |
| Cliente (total) | 87 % | 84 % |
| Cliente, paquete `admision` | 96 % | 100 % |

En el paquete `admision` quedan 2 líneas sin cubrir en el cliente y ninguna en el servidor (las clases del servidor tienen 79 líneas cubiertas de 79).
