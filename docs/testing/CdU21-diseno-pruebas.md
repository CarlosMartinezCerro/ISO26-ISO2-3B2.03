# CdU21 · Consultar estadísticas de mis solicitudes: diseño de las pruebas

Requisito: RF-14, el médico consulta estadísticas de sus solicitudes (tiempos de espera, uso de recursos y adherencia al seguimiento). Actor: médico. Prioridad: 4.
Metodología: ISO II, T.4 Gestión de Testing, con el formato de [`CdU22-diseno-pruebas.md`](CdU22-diseno-pruebas.md). Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos son ficticios (RGPD).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`M1`, `S2`...) y los casos se escriben con esos códigos. Se definen en el apartado 4.
- Identificador: `unidad-criterio-número`. Unidades: `SM` servicio (consultar, **método crítico**), `SK` sus constructores, `SA` sus funciones auxiliares (`enPeriodo`, `redondear`); `CE` controlador del servidor, `CK` su constructor; `RE` ruta REST, `RF` lectura de fechas de la ruta, `RK` su constructor; `CC` controlador del cliente (**método crítico del cliente**), `CK` sus constructores; `HE` cliente HTTP, `HR` construcción de la ruta, `HU` constructores; `VT` ventana, `VF` formato de los textos. Criterios: `EU` each use, `PW` pairwise, `VL` valores límite, `DC` decisiones, `MC` MC/DC, `CJ` conjetura de errores.
- El CdU21 es nuevo: **no hay tests anteriores**, así que la columna «Test actual» del CdU22 no se pone. Se mantiene **= ID** para los casos con las mismas entradas que otro.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**. El estado de cada uno está en el anexo C.
- **Resultado esperado de SM**: `OK(sol pen cit can esp tipo sala real adh)` con `esp = citas/media/mínimo/máximo` (días) y `adh = vencidas/citadas/porcentaje`; `-` si no hay dato. Lo calcula un **oráculo independiente** (un programa auxiliar que no forma parte del proyecto) a partir del juego de datos del apartado 4.1, no el propio código probado.
- **Hoy** es el 08/12/2026 en todas las pruebas (reloj fijo). **VL** valores límite: variante **pesada** (el límite, el anterior y el siguiente) sobre las fechas del periodo, porque un día de más o de menos cambia qué solicitudes cuentan.

---

## 1. Pseudocódigo

### 1.1 `ServicioEstadisticasMedicoImpl.consultar` (servidor)

```
consultar(dni, desde, hasta):
  d1  si dni == null || dni en blanco           → NI("El DNI del médico es obligatorio.")
      dni = dni.trim().toUpperCase()
  d2  si !medicos.esMedico(dni)                 → UNM("El usuario X no es un médico.")
      fin = (hasta == null ? hoy : hasta)
  d3  si fin > hoy                              → NI("La fecha de fin no puede ser posterior a hoy.")
  d4  si desde != null && desde > fin           → NI("La fecha de inicio no puede ser posterior a la fecha de fin.")
      para cada solicitud de solicitudes.buscarPorMedico(dni)       (ISE si falla la base de datos)
  d5    si !enPeriodo(fecha, desde, fin) → siguiente
        contar por estado (PENDIENTE / CITADA / CANCELADA)
  d6    si CANCELADA → siguiente
  d7    si no tiene cita o la cita está CANCELADA → siguiente
        sumar la cita a su tipo de prueba y a su sala; d8 si REALIZADA → realizadas++
  d9    si la solicitud tiene fecha → espera = días(fecha solicitud → fecha cita)
      para cada repetición de los seguimientos del médico:
  d10   si CANCELADA, anterior a desde o posterior a fin → siguiente
        vencidas++; d11 si CITADA → citadas++
      media de esperas con un decimal, mínimo y máximo (null si no hay); adherencia = citadas · 100 / vencidas (null si 0)

enPeriodo(fecha, desde, fin):  d12 si fecha == null → desde == null   ·   si no (desde == null || día ≥ desde) && día ≤ fin
```

### 1.2 `ControladorEstadisticasMedico` (servidor)

```
consultar(dni, desde, hasta):
      e = servicio.consultar(...)   → (true, e.solicitudes == 0 ? SIN_SOLICITUDES : CORRECTO, e)
      NI, UNM → (false, mensaje de la excepción, null) · otra RuntimeException → (false, ERROR_INTERNO, null)
```

### 1.3 `RutasEstadisticasMedico` (servidor)

```
GET /medicos/{dniMedico}/estadisticas?desde=AAAA-MM-DD&hasta=AAAA-MM-DD
  d1  si desde o hasta no son una fecha ISO válida → 400 FECHA_NO_VALIDA       (vacío = sin límite)
  d2  resultado.correcto ? 200 : 400
```

### 1.4 `ControladorEstadisticasMedicoImpl.consultar` (cliente)

```
  d1  si dni == null || en blanco        → error SIN_DNI
  d2  si hasta != null && hasta > hoy    → error FIN_FUTURO
  d3  si desde != null && desde > (hasta o hoy) → error PERIODO
      resultado = cliente.consultar(dni.trim(), desde, hasta)        (ErrorComunicacion → SIN_CONEXION)
  d4  si resultado == null || sin mensaje → SIN_CONEXION
  d5  si correcto y con estadísticas     → mostrar estadísticas
  d6  si correcto sin estadísticas       → SIN_CONEXION        si no → error(mensaje)
```

### 1.5 `ClienteEstadisticasMedicoHttp` y `VentanaEstadisticasMedico` (cliente)

El cliente HTTP rechaza un DNI `null` (`IllegalArgumentException`), codifica el DNI en la ruta, añade solo las fechas que haya y convierte en `ErrorComunicacionException` una respuesta `null`, sin mensaje o correcta sin estadísticas, y cualquier fallo de red o de URL. La ventana recorta el DNI, lee las fechas de dos `DatePicker` y da formato a los números (un decimal con coma, «—» si no hay dato, tipos y salas en orden alfabético).

---

## 2. Unidades de prueba

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioEstadisticasMedicoImpl` (**método crítico**) | `consultar` / constructores / `enPeriodo`, `redondear` | SM / SK / SA |
| servidor | `ControladorEstadisticasMedico` | `consultar` / constructor | CE / CK |
| servidor | `RutasEstadisticasMedico` | `GET /medicos/{dniMedico}/estadisticas` / `fecha` / constructor | RE / RF / RK |
| cliente | `ControladorEstadisticasMedicoImpl` (**método crítico del cliente**) | `consultar` / constructores | CC / CK |
| cliente | `ClienteEstadisticasMedicoHttp` | `consultar` / `ruta` / constructores | HE / HR / HU |
| cliente | `VentanaEstadisticasMedico` | lectura, `mostrarEstadisticas`, `mostrarError`, botón / textos | VT / VF |

En SM los repositorios son los **reales en memoria** (`SolicitudRepositorioEnMemoria`, `CitaRepositorioEnMemoria`, `SolicitudSeguimientoRepositorioEnMemoria`) con un juego de datos fijo, el registro de médicos es el simulado del equipo y el reloj es fijo. El de solicitudes se envuelve para poder fallar (R2).

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioEstadisticasMedico`, `ClienteEstadisticasMedico`, `ControladorEstadisticasMedico` (cliente) y `VistaEstadisticasMedico` | No tienen código. Su Javadoc es el oráculo de sus implementaciones. |
| Records `EstadisticasSolicitudesMedico`, `ResultadoEstadisticasMedico` y `DatosEstadisticasInvalidosException` | Solo contienen datos. Se prueban a través de SM, CE, RE, CC y HE. |
| Paquete `estadisticas` del CdU36 (`ServicioEstadisticasImpl`...) | Es otro caso de uso (estadísticas globales) con sus propias pruebas; el CdU21 no lo usa ni lo cambia. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SM | `dniMedico` (M), `desde` (D), `hasta` (H) | repositorios, registro, reloj | **Solicitudes y citas** del médico (S), **seguimientos** (G), **base de datos** (R), fecha de hoy |
| CE | dni, desde, hasta | `servicio` | Respuesta del servicio (V) |
| RE | DNI de la ruta, `desde`, `hasta` | `controlador` | Respuesta del servicio |
| CC | — | `vista`, `cliente`, reloj | DNI y fechas de la vista (M, D, H) y respuesta del cliente HTTP (S) |
| HE | dni, desde, hasta | URL y `http` | Respuesta del servidor o fallo de red |
| VT / VF | — | lo escrito y lo mostrado | — |

---

## 4. Valores de prueba

### 4.1 SM · `ServicioEstadisticasMedicoImpl.consultar`

| Var. | Código | Valor | Clase |
|---|---|---|---|
| M DNI | M1 / M2 | `00000001R` / `␣00000001r␣` (CJ) | válidas |
| | M3 / M4 / M5 | `null` / `""` / `␣␣` | inválidas |
| | M6 | `12345678Z` (no es médico) | inválida (UNM) |
| D desde | D1 | `null` (desde el principio) | válida |
| | D2 | 08/11/2026 | válida |
| | D3 | 08/12/2026 = hoy (VL: periodo de un día si el fin es hoy) | válida con H1/H2, inválida con H4 |
| | D4 | 09/12/2026 = hoy + 1 (VL) | inválida (posterior al fin) |
| H hasta | H1 / H2 | `null` (hoy) / 08/12/2026 = hoy (VL) | válidas |
| | H3 | 09/12/2026 = hoy + 1 (VL) | inválida (NI fin) |
| | H4 | 28/11/2026 | válida |
| S solicitudes | S0 | ninguna | válida |
| | S1 | juego base (abajo) | válida |
| | S2 | S1 + SOL-9: solicitada el 28/11 con cita el 26/11 (cita **anterior** a la solicitud, CJ) | válida ⚠ |
| | S3 | S1 con la cita de SOL-2 cancelada | válida |
| G seguimientos | G0 / G1 | ninguno / juego base (abajo) | válidas |
| R base de datos | R1 / R2 | responde / falla al leer las solicitudes | válida / inválida (ISE) |

**Juego base S1** (médico `00000001R` salvo SOL-7):

| Solicitud | Estado | Fecha solicitud | Cita | Sala · tipo · estado | Espera |
|---|---|---|---|---|---|
| SOL-1 | PENDIENTE | 01/12 | — | — | — |
| SOL-2 | CITADA | 20/11 | 30/11 | Sala 1 · TAC · ASIGNADA | 10 |
| SOL-3 | CITADA | 10/11 | 25/11 | Sala 2 · Resonancia · REALIZADA | 15 |
| SOL-4 | CANCELADA | 15/11 | 29/11 | Sala 1 · TAC · CANCELADA | no cuenta |
| SOL-5 | CITADA | **sin fecha** | 02/12 | Sala 1 · TAC · CONFIRMADA | no tiene |
| SOL-6 | CITADA | 01/10 | 05/10 | Sala 1 · TAC · REALIZADA | 4 |
| SOL-7 | CITADA (**otro médico**) | 20/11 | 30/11 | Sala 3 · TAC | nunca cuenta |
| SOL-8 | CITADA | 08/12 = hoy | 09/12 | Sala 2 · TAC · ASIGNADA | 1 |

**Juego base G1** (repeticiones del médico): 15/11 CITADA, 25/11 PENDIENTE_CITA, 01/12 CANCELADA, 20/12 PENDIENTE_CITA (futura), 20/10 CITADA, 08/12 = hoy CITADA; y una del otro médico (20/11 CITADA, nunca cuenta).

Salidas: `OK(...)` (formato de «Cómo leer las tablas»), `NI(dni)`, `NI(fin)`, `NI(periodo)`, `UNM`, `ISE`.

### 4.2 SA · funciones auxiliares

`enPeriodo` con periodo 08/11–28/11 (VL pesada en los dos extremos): 07/11, 08/11, 28/11, 29/11; fecha `null` con y sin inicio; 01/01/1990 sin inicio. `redondear`: 66,66666 → 66,7; 8,65 → 8,7; 8,64 → 8,6; 0 → 0.

### 4.3 CE, RE y RF

CE: V1 con solicitudes, V2 sin solicitudes, V3 NI, V4 UNM, V5 ISE, V6 otra excepción. RE: las dos fechas, ninguna, solo `desde`, vacías (`desde=&hasta=`), DNI que el servicio rechaza; fechas mal formadas `08/11/2026`, mes 13, `2026-02-30`, `ayer`; DNI con espacios codificados; 29/02 de año bisiesto (2028) y no bisiesto (2026); POST. RF: `null`, `""`, `␣␣␣`, `␣2026-11-08␣`.

### 4.4 CC · `ControladorEstadisticasMedicoImpl.consultar`

| Var. | Código | Valor | Clase |
|---|---|---|---|
| M DNI | M1 / M2 | `00000001R` / `␣00000001R␣` | válidas |
| | M3 / M4 / M5 | `""` / `null` / `␣␣` | inválidas |
| D desde | D1 / D2 / D3 | sin elegir / 08/11 / hoy | válidas |
| | D4 | hoy + 1 | inválida (PERIODO) |
| H hasta | H1 / H2 / H4 | sin elegir / hoy / 28/11 | válidas |
| | H3 | hoy + 1 | inválida (FIN_FUTURO) |
| S respuesta | S1 / S2 / S3 | con estadísticas / sin solicitudes / rechazo con motivo | válidas |
| | S4 / S5 | `null` / `ErrorComunicacionException` | inválidas |
| | S6 / S7 / S8 | rechazo sin mensaje / correcta sin estadísticas / mensaje en blanco (CJ) | inválidas |

### 4.5 HE, HR, HU, VT y VF

HE: 200 con estadísticas completas; 400 con motivo; estadísticas mínimas con un campo de más; `null`, `""`, HTML, `{}`, correcta sin estadísticas, mensaje en blanco; DNI `null`; servidor parado; URL sin `http://`; hilo interrumpido; barras finales. HR: sin fechas, solo desde, solo hasta, las dos, DNI con espacio y barra. VT: DNI con y sin espacios, en blanco, `null`; fechas elegidas y sin elegir; estadísticas completas, vacías y un error después de unas estadísticas; botón; título. VF: espera y adherencia con 0 (VL), 0,0, 12,5, 100,0 y con media `null` aunque haya citas (CJ).

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Variables | Producto cartesiano |
|---|---|---|
| SM | M(6) × D(4) × H(4) × S(4) × G(2) × R(2) | 1 536 |
| SM, pairwise (M y H válidos) | M(2) × D(4) × H(3) × S(4) × G(2) × R(2) | 384 |
| CE | V(6) | 6 |
| RE | ruta(13) | 13 |
| CC | M(5) × D(4) × H(4) × S(8) | 640 |
| HE | respuesta(9) | 9 |

---

## 6. Each use

**Los valores válidos se combinan entre sí y cada valor inválido va solo.**

### 6.1 SM

| Id | Objetivo | Entradas (M D H S G R) | Resultado esperado |
|---|---|---|---|
| SM-EU-01 | Periodo desde 08/11 hasta hoy | M1 D2 H1 S1 G1 R1 | `OK(sol=5 pen=1 cit=3 can=1 esp=3/8.7/1/15 tipo={Resonancia=1, TAC=2} sala={Sala 1=1, Sala 2=2} real=1 adh=3/2/66.7)` |
| SM-EU-02 | Sin inicio, fin hoy, DNI con espacios y minúscula | M2 D1 H2 S1 G1 R1 | `OK(sol=7 ... esp=4/7.5/1/15 ... real=2 adh=4/3/75.0)` (cuenta SOL-5 sin fecha y SOL-6) |
| SM-EU-03 | Periodo cerrado 08/11–28/11 | M1 D2 H4 S1 G1 R1 | `OK(sol=3 pen=0 cit=2 can=1 esp=2/12.5/10/15 ... adh=2/1/50.0)` |
| SM-EU-04 | Sin datos | M1 D1 H1 S0 G0 R1 | `OK(sol=0 ... esp=- tipo={} sala={} real=0 adh=-)` |
| SM-EU-05 | Cita cancelada de una solicitud citada | M1 D2 H1 S3 G1 R1 | `OK(sol=5 ... esp=2/8.0/1/15 tipo={Resonancia=1, TAC=1} sala={Sala 2=2} ...)` |
| SM-EU-06 | Cita anterior a su solicitud | M1 D2 H1 S2 G1 R1 | `OK(sol=6 ... esp=4/6.5/0/15 ...)` ⚠ (la espera de SOL-9 cuenta 0, no −2) |
| SM-EU-07 a 09 | DNI `null`, vacío, en blanco | M3 / M4 / M5 … | NI(dni) |
| SM-EU-10 | No es médico | M6 … | UNM |
| SM-EU-11 | Fin futuro | H3 … | NI(fin) |
| SM-EU-12 | Inicio posterior al fin | D4 … | NI(periodo) |
| SM-EU-13 | Falla la base de datos | R2 … | ISE |

«…» son los valores de SM-EU-01.

### 6.2 SM · valores límite y conjetura

| Id | Entradas | Resultado esperado |
|---|---|---|
| SM-VL-01 / 02 | D3 con H1 / con H2 (periodo de un día: hoy) | `OK(sol=1 ... esp=1/1.0/1/1 tipo={TAC=1} sala={Sala 2=1} real=0 adh=1/1/100.0)` |
| SM-VL-03 = SM-EU-11 | H3 (hoy + 1) | NI(fin) |
| SM-VL-04 = SM-EU-12 | D4 (hoy + 1) | NI(periodo) |
| SM-CJ-01 = SM-EU-06 | S2 | espera mínima 0 ⚠ |
| SM-CJ-02 | D3 con H4 (inicio hoy, fin 28/11) | NI(periodo) |
| SM-CJ-03 | M2 D1 H1 S1 G0 | adherencia `-` (sin seguimientos no hay porcentaje, no 0 %) |
| SM-CJ-04 | ` 00000001r `, desde 08/11, sin fin | el resultado lleva `00000001R`, desde 08/11 y hasta = hoy |

### 6.3 Resto de unidades

| Unidad | Casos | Entradas → resultado esperado |
|---|---|---|
| SK | SK-EU-01 a 06 | cada dependencia `null` → `NullPointerException`; con el reloj del sistema → funciona |
| SA | SA-VL-01 a 11 | 07/11 → fuera; 08/11 y 28/11 → dentro; 29/11 → fuera; sin fecha → dentro solo sin inicio; 1990 sin inicio → dentro; redondeos del apartado 4.2 |
| CE / CK | CE-EU-01 a 06, CK-EU-01 | V1 → (true, CORRECTO, las estadísticas); V2 → (true, SIN_SOLICITUDES, las estadísticas); V3, V4 → (false, mensaje, null); V5, V6 → (false, ERROR_INTERNO, null); los datos llegan tal cual; servicio `null` |
| RE / RF / RK | RE-EU-01 a 10, RE-CJ-01 y 02, RF-EU-01 a 04, RK-EU-01 | fechas correctas o ausentes → 200 y llegan al servicio como `LocalDate` o `null`; `desde=&hasta=` → `null`; DNI rechazado → 400 con el motivo; `08/11/2026`, mes 13, `2026-02-30`, `ayer` → 400 FECHA_NO_VALIDA sin llamar al servicio; `%20` → el DNI llega con sus espacios; 29/02/2028 → 200 y 29/02/2026 → 400; POST → 404/405 |
| CC / CK | CC-EU-01 a 15, CC-VL-01 a 04, CK-EU-01 a 04 | válidos → se muestran las estadísticas y se envía el DNI recortado y las fechas tal cual; M3 a M5 → SIN_DNI; H3 → FIN_FUTURO; D4, y D3 con H4 → PERIODO, sin llamar al servidor; S3 → el motivo; S4 a S8 → SIN_CONEXION; D3 con H2 o sin fin → se consulta (periodo de un día) |
| HE / HR / HU | HE-EU-01 a 13, HE-CJ-01, HR-EU-01 a 04, HR-CJ-01, HU-EU-01 a 03 | apartado 4.5 |
| VT / VF | VT-EU-01 a 11, VF-VL-01 a 03, VF-CJ-01 | `5 (pendientes 1, citadas 3, canceladas 1)`; `media 8,7 días (mínimo 1, máximo 15) en 3 citas`; `por prueba: Resonancia 1, TAC 2; por sala: Sala 1 1, Sala 2 2; realizadas: 1`; `66,7 % (2 de 3 repeticiones citadas)`; sin datos «—»; un error vacía los textos |

---

## 7. Pairwise

### 7.1 SM

**Qué se combina.** Los valores válidos de M y H, **todos** los de D (D3 y D4 solo son inválidos según el fin, así que se combinan con H) y todos los estados del sistema (S, G, R). Los DNI inválidos y el fin futuro cortan la ejecución en la primera validación: se prueban solos en each use.

**Construcción.** Algoritmo voraz por casos (tipo AETG), como en el CdU9: cada caso nuevo empieza por un par sin cubrir y elige, para cada variable, el valor que cubre más pares nuevos; se repite con 60 semillas y se queda el conjunto más pequeño. Salen **16 casos**, el mínimo posible (D y S tienen 4 valores: 4 × 4 = 16), frente a 384. Un programa auxiliar ha comprobado los **118 pares**: no falta ninguno. Los resultados esperados los da el oráculo independiente. Los casos están en `servidor/src/test/resources/cdu21/sm-pairwise.csv`.

| Id | M | D | H | S | G | R | Resultado esperado |
|---|---|---|---|---|---|---|---|
| SM-PW-01 | M2 | D1 | H1 | S0 | G0 | R2 | `ISE` |
| SM-PW-02 | M1 | D4 | H2 | S0 | G1 | R1 | `NI(periodo)` |
| SM-PW-03 | M2 | D2 | H4 | S3 | G1 | R1 | `OK(sol=3 pen=0 cit=2 can=1 esp=1/15.0/15/15 tipo={Resonancia=1} sala={Sala 2=1} real=1 adh=2/1/50.0)` |
| SM-PW-04 | M1 | D3 | H4 | S2 | G0 | R2 | `NI(periodo)` |
| SM-PW-05 | M2 | D3 | H2 | S1 | G0 | R1 | `OK(sol=1 pen=0 cit=1 can=0 esp=1/1.0/1/1 tipo={TAC=1} sala={Sala 2=1} real=0 adh=-)` |
| SM-PW-06 | M1 | D2 | H1 | S1 | G1 | R2 | `ISE` |
| SM-PW-07 | M1 | D1 | H1 | S2 | G1 | R1 | `OK(sol=8 pen=1 cit=6 can=1 esp=5/6.0/0/15 tipo={Resonancia=1, TAC=5} sala={Sala 1=4, Sala 2=2} real=2 adh=4/3/75.0)` ⚠ |
| SM-PW-08 | M1 | D4 | H1 | S3 | G0 | R2 | `NI(periodo)` |
| SM-PW-09 | M2 | D2 | H2 | S2 | G0 | R2 | `ISE` |
| SM-PW-10 | M2 | D4 | H4 | S1 | G0 | R1 | `NI(periodo)` |
| SM-PW-11 | M1 | D3 | H1 | S3 | G1 | R1 | `OK(sol=1 pen=0 cit=1 can=0 esp=1/1.0/1/1 tipo={TAC=1} sala={Sala 2=1} real=0 adh=1/1/100.0)` |
| SM-PW-12 | M1 | D1 | H2 | S3 | G0 | R1 | `OK(sol=7 pen=1 cit=5 can=1 esp=3/6.7/1/15 tipo={Resonancia=1, TAC=3} sala={Sala 1=2, Sala 2=2} real=2 adh=-)` |
| SM-PW-13 | M1 | D3 | H4 | S0 | G0 | R1 | `NI(periodo)` |
| SM-PW-14 | M1 | D1 | H4 | S1 | G0 | R1 | `OK(sol=5 pen=0 cit=4 can=1 esp=3/9.7/4/15 tipo={Resonancia=1, TAC=3} sala={Sala 1=3, Sala 2=1} real=2 adh=-)` |
| SM-PW-15 | M1 | D2 | H1 | S0 | G0 | R1 | `OK(sol=0 pen=0 cit=0 can=0 esp=- tipo={} sala={} real=0 adh=-)` |
| SM-PW-16 | M1 | D4 | H1 | S2 | G0 | R1 | `NI(periodo)` |

### 7.2 Comprobación con PICT

`docs/testing/CdU21-SM.pict.txt` es el modelo para la herramienta PICT de Microsoft y `CdU21-SM.semilla.txt`, los 16 casos. Con `pict CdU21-SM.pict.txt /e:CdU21-SM.semilla.txt`, PICT no debe añadir ningún caso.

### 7.3 Resto de unidades

CE, RE, HE y VF tienen una sola variable que decide la salida; en CC las validaciones cortan en orden. Each use, valores límite, MC/DC y conjetura de errores ya cubren todos sus valores. No se hace pairwise.

---

## 8. Cobertura de decisiones

### 8.1 SM y SA (1.1)

| Decisión | true | false |
|---|---|---|
| d1 DNI vacío | SM-DC-02 = SM-EU-07 | SM-DC-01 = SM-EU-01 |
| d2 no es médico | SM-DC-03 = SM-EU-10 | SM-DC-01 |
| d3 fin futuro | SM-DC-04 = SM-EU-11 | SM-DC-01 |
| d4 inicio posterior al fin | SM-DC-05 = SM-EU-12 | SM-DC-01 |
| d5 fuera del periodo | SM-DC-01 (SOL-6) | SM-DC-01 (SOL-2) |
| d6 cancelada | SM-DC-01 (SOL-4) | SM-DC-01 (SOL-2) |
| d7 sin cita o cita cancelada | SM-DC-01 (SOL-1), SM-EU-05 (SOL-2) | SM-DC-01 (SOL-2) |
| d8 cita realizada | SM-DC-01 (SOL-3) | SM-DC-01 (SOL-2) |
| d9 con fecha de solicitud | SM-DC-01 | SM-EU-02 (SOL-5) |
| d10 repetición fuera o cancelada | SM-DC-01 (20/10, 01/12, 20/12) | SM-DC-01 (15/11) |
| d11 repetición citada | SM-DC-01 (15/11) | SM-DC-01 (25/11) |
| sin esperas / sin vencidas | SM-DC-07 = SM-EU-04 | SM-DC-01 |
| d12 fecha `null` (enPeriodo) | SA-VL-05 y 06 | SA-VL-01 a 04 |

### 8.2 Resto de unidades

| Unidad | Decisión | true | false |
|---|---|---|---|
| CE | hay solicitudes | CE-DC-01 = CE-EU-01 | CE-DC-02 = CE-EU-02 |
| RE | d1 fecha no válida | RE-DC-03 = RE-EU-06 | RE-DC-01 |
| RE | d2 correcto | RE-DC-01 = RE-EU-01 | RE-DC-02 = RE-EU-05 |
| CC | d1 DNI vacío | CC-DC-02 = CC-EU-04 | CC-DC-01 |
| CC | d2 fin futuro | CC-DC-03 = CC-EU-07 | CC-DC-01 |
| CC | d3 periodo no válido | CC-DC-04 = CC-EU-08 | CC-DC-01 |
| CC | d4 respuesta nula o sin mensaje | CC-DC-06 = CC-EU-11, CC-EU-13 | CC-DC-01 |
| CC | d5 / d6 con o sin estadísticas | CC-DC-01 / CC-DC-08 = CC-EU-14 | CC-DC-05 = CC-EU-10 |
| CC | excepción del cliente | CC-DC-07 = CC-EU-12 | CC-DC-01 |
| HE | respuesta no válida | HE-DC-02 = HE-EU-04 | HE-DC-01 = HE-EU-01 |
| HE | fallo de red | HE-DC-03 = HE-EU-11 | HE-DC-01 |

---

## 9. MC/DC

Java evalúa en cortocircuito: en la fila en la que domina una condición, las siguientes no se evalúan («–»).

### 9.1 SM · d1, `dni == null || dni.isBlank()`

| Fila | A (null) | B (en blanco) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SM-MC-02 = SM-EU-07 (M3) |
| 2 | false | true | true | B | SM-MC-03 = SM-EU-08 (M4) |
| 3 | false | false | false | A y B | SM-MC-01 = SM-EU-01 |

### 9.2 SM · d10, `CANCELADA || (desde != null && prevista < desde) || prevista > fin`

| Fila | A (cancelada) | B1 (hay inicio) | B2 (antes del inicio) | C (después del fin) | Resultado | Caso (repetición de G1 en SM-EU-01) |
|---|---|---|---|---|---|---|
| 1 | true | – | – | – | true | 01/12 CANCELADA |
| 2 | false | true | true | – | true | 20/10 |
| 3 | false | true | false | true | true | 20/12 |
| 4 | false | true | false | false | false | 15/11 |
| 5 | false | false | – | false | false | 20/10 en SM-EU-02 (sin inicio) |

La fila 5 frente a la 2 muestra el efecto de B1 (con B2 «–»); la 4 frente a la 2, el de B2; la 4 frente a la 3, el de C; la 4 frente a la 1, el de A.

### 9.3 CC · d4, `resultado == null || mensaje == null || mensaje.isBlank()`

S4 (`null`) domina la primera, S6 (sin mensaje) la segunda, S8 (en blanco) la tercera y S1 las hace falsas todas (CC-EU-11, 13, 15 y 01).

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | VL / CJ | Decisiones | MC/DC |
|---|---|---|---|---|---|---|
| SM / SK / SA | 1 536 / 5 / — | 13 / 6 / — | 16 | 4 VL, 4 CJ / — / 11 VL | 12 (= EU) | 5 (= EU) |
| CE / CK | 6 / 1 | 6 / 1 | — | — | 2 (= EU) | — |
| RE / RF / RK | 13 | 10 / 4 / 1 | — | 2 CJ | 3 (= EU) | — |
| CC / CK | 640 / 3 | 15 / 4 | — | 4 VL | 8 (= EU) | 4 (= EU) |
| HE / HR / HU | 9 | 13 / 4 / 3 | — | 2 CJ | 3 (= EU) | — |
| VT / VF | — | 11 | — | 3 VL, 1 CJ | — | — |

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4; los inválidos, solos.
- **Pairwise:** los 118 pares de SM.
- **Decisiones:** todas las de SM, SA, CE, RE, CC y HE, con true y false.
- **MC/DC:** el DNI vacío (SM), el filtro de repeticiones (SM) y la respuesta no válida (CC).
- **Valores límite (pesada):** periodo de un día, fin = hoy / hoy + 1, inicio = hoy / hoy + 1, los dos extremos del periodo en `enPeriodo`, porcentajes 0 y 100.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Reutiliza los repositorios del equipo** (solicitudes, citas y seguimientos) y el registro de médicos del CdU13: por eso SM se prueba con los repositorios reales en memoria y un juego de datos que recorre todos los estados.
- **Las solicitudes antiguas sin fecha** (las creadas antes de que el CdU12 guardara la fecha) solo cuentan si el periodo no tiene inicio (SOL-5, d12).
- **Un oráculo independiente** calcula el resultado de cada caso: con tantos números en la salida, comparar contra el propio código no probaría nada.
- **Datos incoherentes** (una cita anterior a su solicitud, por ejemplo por un cambio manual) daban una espera negativa (PF-1): solo lo destapa la conjetura de errores.

---

## 11. Suposiciones del equipo

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| S-1 | Qué estadísticas se dan | Tiempos de espera (media, mínimo, máximo en días entre la solicitud y su cita), uso de recursos (citas por tipo de prueba y por sala, y realizadas) y adherencia al seguimiento (repeticiones con cita / repeticiones previstas hasta hoy) | Son las tres que nombra RF-14 | Aceptada |
| S-2 | Qué periodo se consulta | Desde la fecha elegida (o el principio) hasta la elegida (o hoy), ambas incluidas; no se admite un fin futuro | Las estadísticas son de lo ya ocurrido | Aceptada |
| S-3 | Qué hacer con una solicitud sin fecha | Solo cuenta si el periodo no tiene inicio y no entra en el tiempo de espera | No se puede saber si está dentro del periodo | Aceptada |
| S-4 | Qué citas cuentan | Las no canceladas de solicitudes no canceladas | Una cita cancelada no usa recursos ni tiene espera real | Aceptada |
| S-5 | Adherencia sin repeticiones vencidas | Sin dato (`null`, «—»), no 0 % | 0 % diría que no ha cumplido nada | Aceptada |
| S-6 | Cómo se identifica el médico | Con su DNI hasta que exista el inicio de sesión (CdU38), comprobado con el registro de médicos | Mismo criterio que el CdU13 y el CdU14 | Aceptada |
| PF-1 | Una cita anterior a su solicitud | La espera de esa cita cuenta 0 días | Una espera negativa no tiene sentido y falsea la media y el mínimo | Aceptada y corregida |

---

## Anexo A. Posibles fallos

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PF-1 | La espera de una cita anterior a su solicitud es negativa (−2 días) y baja la media | Cuenta 0 días | Suposición aceptada (apartado 11) | SM-EU-06 = SM-CJ-01; SM-PW-07 |

---

## Anexo B. Implementación (fase 2)

- Clases terminadas en `CdU21Test`, en el mismo paquete que la clase probada: `ServicioEstadisticasMedicoImplCdU21Test` (paquete `estadisticas`), `ControladorEstadisticasMedicoCdU21Test` y `RutasEstadisticasMedicoCdU21Test` (servidor); `ControladorEstadisticasMedicoImplCdU21Test`, `ClienteEstadisticasMedicoHttpCdU21Test` y `VentanaEstadisticasMedicoCdU21Test` (cliente).
- Agrupación con `@Nested` por criterio; `@ParameterizedTest` con `@CsvSource` o, para el pairwise de SM, `@CsvFileSource` sobre `servidor/src/test/resources/cdu21/sm-pairwise.csv`. `@DisplayName` con el identificador del caso.
- Un intérprete (`comprobar`) prepara el escenario a partir de los códigos, ejecuta el caso y compara un **resumen** de las estadísticas con el del oráculo.
- Dobles manuales: repositorio de solicitudes que falla según R, reloj fijo, servicio falso, cliente HTTP falso, vista falsa y un `HttpServer` del JDK. RE arranca Javalin en un puerto libre.

### JaCoCo en rutas con caracteres no ASCII

Igual que en el CdU22: si la ruta del proyecto tiene «º» (por ejemplo `3ºINGENIERIA INFORMATICA`), JaCoCo no genera el informe y se salta las reglas sin error. La cobertura del anexo C se midió en una ruta sin caracteres especiales.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Tests nuevos contra el código sin corregir: servidor 78 (75 pasan, 3 fallan); cliente 53 (todos pasan). Los 3 fallos son casos ⚠ de PF-1. En `RutasEstadisticasMedicoCdU21Test` fallaron además 6 casos por una errata del propio test (el separador `|` del resultado coincidía con el de `@CsvSource`); se cambió por `;` sin cambiar los casos.

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PF-1 | SM-EU-06 = SM-CJ-01; SM-PW-07 | `esp=4/6.0/-2/15` en lugar de `4/6.5/0/15` (y `5/5.6/-2/15` en SM-PW-07) |

### Fallos corregidos

| Código | Corrección | Casos que ahora pasan |
|---|---|---|
| PF-1 | `ServicioEstadisticasMedicoImpl.consultar` usa `Math.max(0, días)` | Los 3 de PF-1 |

Las entradas y los oráculos de los tests no se han cambiado.

### Fallos sin corregir: tests desactivados

Ninguno.

### Surefire (segunda ejecución)

| Clase nueva | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| `ServicioEstadisticasMedicoImplCdU21Test` | 54 | 54 | 0 | 0 |
| `ControladorEstadisticasMedicoCdU21Test` | 7 | 7 | 0 | 0 |
| `RutasEstadisticasMedicoCdU21Test` | 17 | 17 | 0 | 0 |
| `ControladorEstadisticasMedicoImplCdU21Test` | 19 | 19 | 0 | 0 |
| `ClienteEstadisticasMedicoHttpCdU21Test` | 20 | 20 | 0 | 0 |
| `VentanaEstadisticasMedicoCdU21Test` | 14 | 14 | 0 | 0 |

En total, 78 tests nuevos en el servidor y 53 en el cliente, sin fallos. El resto de tests de los dos módulos sigue igual que en develop.

### JaCoCo (segunda ejecución)

| Módulo | Clase | LINE | BRANCH | Regla (75 % LINE del equipo) |
|---|---|---|---|---|
| servidor | `ServicioEstadisticasMedicoImpl` (crítica) | 75/75 (100 %) | 62/62 (100 %) | cumple |
| servidor | `ControladorEstadisticasMedico` | 9/9 (100 %) | 2/2 (100 %) | cumple |
| servidor | `RutasEstadisticasMedico` | 15/15 (100 %) | 6/6 (100 %) | cumple |
| cliente | `ControladorEstadisticasMedicoImpl` (crítica) | 33/33 (100 %) | 26/26 (100 %) | cumple |
| cliente | `ClienteEstadisticasMedicoHttp` | 39/39 (100 %) | 18/18 (100 %) | cumple |
| cliente | `VentanaEstadisticasMedico` | 77/77 (100 %) | 14/14 (100 %) | cumple |
