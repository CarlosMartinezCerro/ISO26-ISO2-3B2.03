# CdU7 · Notificar informe: diseño de las pruebas

Requisito: Req2, el sistema avisa al paciente cuando su informe está disponible (por SMS o en la aplicación) y lo guarda en su historial de notificaciones.
Metodología: ISO II, T.4 Gestión de Testing, con el formato de [`CdU22-diseno-pruebas.md`](CdU22-diseno-pruebas.md). Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes son ficticios (RGPD).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`C1`, `E4`...) y los casos se escriben con esos códigos. Se definen en el apartado 4.
- Identificador: `unidad-criterio-número`. Unidades: `SI` servicio (notificar informe, **método crítico**), `SM` texto del aviso (`mensaje`), `SC` constructor del servicio; `CI` controlador del servidor, `CK` su constructor; `RT` ruta REST, `RK` su constructor; `CC` controlador del cliente (**método crítico del cliente**), `CK` su constructor; `HI` cliente HTTP, `HU` sus constructores; `VT` ventana. Criterios: `EU` each use, `PW` pairwise, `VL` valores límite, `DC` decisiones, `MC` MC/DC, `CJ` conjetura de errores.
- El CdU7 es nuevo: **no hay tests anteriores**, así que la columna «Test actual» del CdU22 sería siempre ✘ y no se pone. Se mantiene **= ID** para los casos con las mismas entradas que otro.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos. El estado de cada uno está en el anexo C.
- **Post.** postcondición: `env` avisos que llegan a la pasarela y `guard` notificaciones guardadas (servidor); `servidor` llamadas al servidor y `limpio` veces que se vacía el formulario (cliente).
- `␣` es un espacio. **VL** valores límite: variante **pesada** (el límite, el anterior y el siguiente), porque el aviso tiene que caber en los 500 caracteres del mensaje del CdU5.

---

## 1. Pseudocódigo

### 1.1 `ServicioNotificacionInformeImpl` (servidor)

```
notificarInforme(id, canal):
  d1  si canal == null                                          → NI("El campo canal es obligatorio.")
      informe = informes.obtenerInforme(id)                     → INE si no existe · HCND si el historial no responde
  d2  si informe == null || informe.dni == null || informe.dni en blanco → NI("El informe id no tiene paciente.")
      datos = (informe.dni, canal, "Informe disponible", mensaje(id, informe))
      devolver notificaciones.notificar(datos, INFORME)         → reglas del CdU5: NI(mensaje) si pasa de 500,
                                                                  PNE, NI(teléfono), PND, ISE

mensaje(id, informe):
      texto = "Su informe"
  d3  si especialidad != null && especialidad no en blanco → texto += " de " + recortar(especialidad)
  d4  si fecha != null                                     → texto += " del " + dd/MM/yyyy
      texto += " ya está disponible. Puede consultarlo en la aplicación con el número " + id + "."
```

### 1.2 `ControladorNotificacionInforme` (servidor)

```
notificarInforme(id, canal):
      n = servicio.notificarInforme(id, canal)
  d1  si n.canal == SMS → "… por SMS al <teléfono> (NOT-n)."  si no → "… en su aplicación (NOT-n)."
      NI, PNE, INE → (false, mensaje de la excepción) · PND → PASARELA_NO_DISPONIBLE
      HCND → HISTORIAL_NO_DISPONIBLE · ISE → ERROR_INTERNO · otra → se propaga (500)
```

### 1.3 `RutasNotificacionInforme` (servidor)

```
POST /informes/{idInforme}/notificaciones  {"canal": "SMS" | "APLICACION"}
  d1  si idInforme no es un long → 400 INFORME_NO_VALIDO
  d2  si el cuerpo no se puede leer (no es JSON, canal desconocido, vacío) → 400 PETICION_MAL_FORMADA
  d3  canal = (peticion == null ? null : peticion.canal)
  d4  resultado.correcto ? 201 : 400
```

### 1.4 `ControladorNotificarInformeImpl` (cliente)

```
notificar():
  d1  si texto == null || texto en blanco      → error SIN_INFORME
  d2  si texto no es un long                   → error INFORME_INVALIDO
  d3  si id <= 0                               → error INFORME_INVALIDO
  d4  si canal == null                         → error SIN_CANAL
      resultado = cliente.notificarInforme(id, canal)      (ErrorComunicacion → error SIN_CONEXION)
  d5  si resultado == null                     → error SIN_CONEXION
  d6  si resultado.correcto → éxito(mensaje) y limpiar     si no → error(mensaje)
```

### 1.5 `ClienteNotificacionInformeHttp` (cliente)

```
notificarInforme(id, canal):
      POST url + "/informes/" + id + "/notificaciones" con Map.of("canal", canal)
  d1  si el cuerpo es "null" → ErrorComunicacion
      IllegalArgumentException (URL) · IOException (red o JSON) · InterruptedException → ErrorComunicacion
```

### 1.6 `VentanaNotificarInforme` (cliente)

`obtenerIdInforme` recorta el texto (d1: `null` → `""`); `mostrarExito` / `mostrarError` escriben en una etiqueta (verde / rojo); `limpiar` vacía el número de informe; el desplegable usa los canales y la descripción del CdU5.

---

## 2. Unidades de prueba

Son pruebas unitarias: lo que una unidad necesita de otra se sustituye por un doble falso (servicio de informes, pasarela, repositorio que falla, servicio, cliente HTTP, servidor HTTP o vista). En SI el servicio de notificaciones es el **real** del CdU5 (con pacientes y notificaciones en memoria): así se prueba que el aviso cumple sus reglas, que es justo donde está el riesgo (PF-1).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioNotificacionInformeImpl` (**método crítico**) | `notificarInforme` / `mensaje` / constructor | SI / SM / SC |
| servidor | `ControladorNotificacionInforme` | `notificarInforme` / constructor | CI / CK |
| servidor | `RutasNotificacionInforme` | `POST /informes/{idInforme}/notificaciones` / constructor | RT / RK |
| cliente | `ControladorNotificarInformeImpl` (**método crítico del cliente**) | `notificar` / constructor | CC / CK |
| cliente | `ClienteNotificacionInformeHttp` | `notificarInforme` / constructores | HI / HU |
| cliente | `VentanaNotificarInforme` | `obtenerIdInforme`, `obtenerCanal`, `mostrarExito`, `mostrarError`, `limpiar`, `alPulsarNotificar`, celda del canal | VT |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioNotificacionInforme`, `ClienteNotificacionInforme`, `ControladorNotificarInforme` y `VistaNotificarInforme` | No tienen código. Su Javadoc es el oráculo de sus implementaciones. |
| Record `PeticionNotificacionInforme` | Solo contiene datos. Se prueba a través de RT. |
| `ServicioNotificacionesImpl`, `ServicioInformeImpl`, `HistorialClinicoSimulado` | Son del CdU5 y del CdU de informes, con sus propias pruebas. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |
| Lista desplegable abierta de la ventana (`setCellFactory`) | Solo se crea al abrir el desplegable con el ratón. La celda es la misma clase que la del botón, que sí se prueba (VT-EU-16 a 18). |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SI | `idInforme`, `canal` (C) | servicios inyectados | **Informe consultado**: si existe (X), su DNI (D), especialidad (E) y fecha (F); **paciente** (P); **pasarela** (G); **base de datos** (R) |
| SM | `idInforme`, `informe` (E, F) | — | — |
| CI | `idInforme`, `canal` | `servicio` | Respuesta del servicio (V) |
| RT | número de la URL, cuerpo | `controlador` | Respuesta del servicio |
| CC | — | `vista`, `cliente` | Texto del informe (T) y canal (K) de la vista; respuesta del cliente HTTP (S) |
| HI | `idInforme`, `canal` | URL y `http` | Respuesta del servidor o fallo de red |
| VT | — | lo escrito en la ventana | — |

---

## 4. Valores de prueba

### 4.1 SI · `ServicioNotificacionInformeImpl.notificarInforme`

| Var. | Código | Valor | Clase |
|---|---|---|---|
| C canal | C1 / C2 / C3 | SMS / APLICACION / `null` | válida / válida / inválida |
| X informe | X1 | existe | válida |
| | X2 | no existe → `InformeNoEncontradoException` | inválida |
| | X3 | historial no disponible → `HistorialClinicoNoDisponibleException` | inválida |
| | X4 | el servicio de informes devuelve `null` (CJ) | inválida |
| D DNI del informe | D1 / D2 | `12345678Z` / `␣12345678z␣` (CJ: el CdU5 lo normaliza) | válidas |
| | D3 / D4 / D5 | `null` / `""` / `␣` | inválidas |
| E especialidad | E1 | `Radiología` | válida |
| | E2 / E3 | `null` / `␣␣` (CJ: el aviso sale sin especialidad) | válidas |
| | E4 / E5 / E6 | 60 / 61 / 450 caracteres (VL pesada: 60 es lo que cabe sin cortar, 450 es la que hace que el aviso pase de 500) | válidas ⚠ |
| F fecha | F1 / F2 | 30/11/2026 / `null` (CJ) | válidas |
| P paciente | P1 / P2 / P3 | dado de alta con teléfono / sin teléfono / no dado de alta | válida / válida (inválida con SMS) / inválida |
| G pasarela | G1 / G2 | entrega / no disponible | válida / inválida |
| R base de datos | R1 / R2 | guarda / falla al guardar | válida / inválida |

Salidas: `OK(destino)` con tipo INFORME, DNI `12345678Z`, asunto «Informe disponible» y el mensaje de `mensaje`; `NI(campo)`, `INE`, `HCND`, `PNE`, `PND`, `ISE`.

### 4.2 SM · `mensaje`

E1 a E6 con F1, y `Long.MAX_VALUE` como número de informe (el aviso más largo posible). CJ: especialidad con espacios alrededor (`␣␣TAC␣␣`) y sin fecha.

### 4.3 CI · `ControladorNotificacionInforme`

V1 aviso por SMS · V2 aviso en la aplicación · V3 NI · V4 PNE · V5 INE · V6 PND · V7 HCND · V8 ISE · V9 otra excepción.

### 4.4 RT · ruta REST

Número: `7`, `9223372036854775807` (VL máximo), `-1` (lo decide el servicio), `abc`, `9223372036854775808` (VL máximo + 1), `7.5`. Cuerpo: `{"canal":"SMS"}`, `{"canal":"APLICACION"}`, `{}`, `null`, `{"canal":null}`, `{"canal":"FAX"}`, `{"canal":"sms"}` (CJ), `""`, texto que no es JSON.

### 4.5 CC · `ControladorNotificarInformeImpl.notificar`

| Var. | Código | Valor | Clase |
|---|---|---|---|
| T texto | T1 / T2 | `7` / `␣7␣` | válidas |
| | T3 / T4 | `1` / `9223372036854775807` (VL: mínimo y máximo) | válidas |
| | T5 / T6 | `0` / `-1` (VL: mínimo − 1) | inválidas |
| | T7 / T8 | `""` / `null` | inválidas |
| | T9 / T10 / T11 | `abc` / `9223372036854775808` (VL: máximo + 1) / `7.5` | inválidas |
| | T12 / T13 | `+7` / `7␣7` (CJ) | válida (`Long.parseLong` admite el signo) / inválida |
| K canal | K1 / K2 / K3 | SMS / APLICACION / sin elegir | válida / válida / inválida |
| S respuesta | S1 | correcto con mensaje | válida |
| | S2 | rechazo con mensaje | válida |
| | S3 / S4 | `null` / `ErrorComunicacionException` | inválidas |
| | S5 / S6 / S7 | rechazo sin mensaje / correcto sin mensaje / correcto con mensaje en blanco (CJ) | inválidas ⚠ |

### 4.6 HI y HU · cliente HTTP

Respuestas: 201 con resultado, 400 con resultado, resultado con un campo de más; `null`, cuerpo vacío, HTML de error 500, `{}` ⚠, `{"correcto":true}` ⚠, rechazo con mensaje en blanco ⚠. Entradas: informe 1, `Long.MAX_VALUE`, -1; canal `null` ⚠ (CJ). Fallos: servidor parado, URL sin `http://`, hilo interrumpido. Constructores: URL `null`, `HttpClient` `null`, `HttpClient` propio.

### 4.7 VT · ventana

Número escrito: `7`, `␣␣7␣␣`, `""`, `␣␣␣`, `null`. Canal: SMS, APLICACION, sin elegir. Éxito y error (texto y color), limpiar, botón con y sin acción, título.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Variables | Producto cartesiano |
|---|---|---|
| SI | C(3) × D(5) × X(4) × E(6) × F(2) × P(3) × G(2) × R(2) | 8 640 |
| SM | E(6) × F(2) | 12 |
| CI | V(9) | 9 |
| RT | número(6) × cuerpo(9) | 54 |
| CC | T(13) × K(3) × S(7) | 273 |
| HI | respuesta(9) × canal(3) | 27 |

---

## 6. Each use

Como en el CdU22, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos.

### 6.1 SI

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. |
|---|---|---|---|---|
| SI-EU-01 | SMS normal | C1 D1 X1 E1 F1 P1 G1 R1 | OK(600111222) | env=1 guard=1 |
| SI-EU-02 | Aplicación, DNI con espacios y minúscula, especialidad de 60, paciente sin teléfono | C2 D2 X1 E4 F1 P2 G1 R1 | OK(12345678Z) | env=1 guard=1 |
| SI-EU-03 | Especialidad de 61 (se corta) | C1 D2 X1 E5 F1 P1 G1 R1 | OK(600111222) | env=1 guard=1 |
| SI-EU-04 | Especialidad de 450 | C2 D1 X1 E6 F1 P1 G1 R1 | OK(12345678Z) ⚠ | env=1 guard=1 |
| SI-EU-05 | Sin canal | C3 … | NI(canal) | env=0 guard=0 |
| SI-EU-06 a 08 | DNI del informe `null`, vacío, en blanco | D3 / D4 / D5 … | NI(informe) | env=0 guard=0 |
| SI-EU-09 | El servicio de informes devuelve `null` | X4 … | NI(informe) | env=0 guard=0 |
| SI-EU-10 | El informe no existe | X2 … | INE | env=0 guard=0 |
| SI-EU-11 | Historial no disponible | X3 … | HCND | env=0 guard=0 |
| SI-EU-12 | Paciente no dado de alta | P3 … | PNE | env=0 guard=0 |
| SI-EU-13 | SMS a un paciente sin teléfono | C1 P2 … | NI(telefono) | env=0 guard=0 |
| SI-EU-14 | Pasarela caída | G2 … | PND | env=1 guard=0 |
| SI-EU-15 | Falla la base de datos | R2 … | ISE | env=1 guard=0 |
| SI-EU-16 a 18 | Sin especialidad (`null`, en blanco) o sin fecha | E2 / E3 / F2 … | OK(600111222) | env=1 guard=1 |

«…» son los valores de SI-EU-01. En todos los OK se comprueba además el tipo INFORME, el DNI normalizado, el asunto y que el mensaje es el de `mensaje` y lleva el número de informe.

### 6.2 SM

| Id | Entradas | Especialidad en el aviso |
|---|---|---|
| SM-VL-01 | E1 F1 | `Radiología` |
| SM-VL-02 | E4 F1 | las 60 letras |
| SM-VL-03 | E5 F1 | 57 letras y `...` ⚠ |
| SM-VL-04 | E6 F1 | 57 letras y `...` ⚠ |
| SM-VL-05 / 06 | E2 / E3 F1 | sin « de …» |
| SM-VL-07 | E6, número `Long.MAX_VALUE` | termina en `número 9223372036854775807.` y no pasa de 500 ⚠ |
| SM-CJ-01 | `␣␣TAC␣␣`, sin fecha | `Su informe de TAC ya está disponible. …` |

En SM-VL-01 a 06 se comprueba también que el aviso no pasa de 500 caracteres.

### 6.3 CI, RT, CC, HI y VT

| Unidad | Casos | Entradas → resultado esperado |
|---|---|---|
| CI | CI-EU-01 a 09 | V1 → `(true, "Se ha avisado al paciente 12345678Z del informe 7 por SMS al 600111222 (NOT-003).", NOT-003)`; V2 → `"… en su aplicación (NOT-004)."`; V3, V4, V5 → `(false, mensaje de la excepción)`; V6 → PASARELA_NO_DISPONIBLE; V7 → HISTORIAL_NO_DISPONIBLE; V8 → ERROR_INTERNO; V9 → se propaga. Se comprueba que el número y el canal llegan tal cual |
| CK / RK / SC | CK-EU-01, RK-EU-01, SC-EU-01 y 02 | dependencia `null` → `NullPointerException` |
| RT | RT-EU-01 a 13 | `7`/SMS, `7`/APLICACION y `Long.MAX_VALUE` → 201; `-1` → 201 (lo decide el servicio); `abc`, `Long.MAX_VALUE + 1` y `7.5` → 400 INFORME_NO_VALIDO sin llamar al servicio; no JSON, `FAX` y `""` → 400 PETICION_MAL_FORMADA; `null` → 400 PETICION_MAL_FORMADA (Javalin no admite un cuerpo `null`); `{}` y `{"canal":null}` → canal `null` al servicio y 400 «El campo canal es obligatorio.» |
| RT | RT-CJ-01 a 03 | `sms` en minúsculas → 400 PETICION_MAL_FORMADA; fallo no previsto → 500; GET → 404/405 |
| CC | CC-EU-01 a 04 | T1 K1 S1, T2 K2 S1, T3 K1 S1, T4 K2 S1 → éxito, una llamada con el número y canal, se limpia |
| CC | CC-EU-05 a 12 | T7, T8 → SIN_INFORME; T9, T10, T11, T5, T6 → INFORME_INVALIDO; K3 → SIN_CANAL. Sin llamar al servidor ni limpiar |
| CC | CC-EU-13 a 17 | S2 → error con el mensaje del servidor; S3, S4 → SIN_CONEXION; S5, S6 → SIN_CONEXION ⚠. Una llamada, sin limpiar |
| CC | CC-CJ-01 a 03 | T12 `+7` → éxito con 7; T13 `7␣7` → INFORME_INVALIDO; S7 → SIN_CONEXION ⚠ |
| HI | HI-EU-01 a 03 | 201, 400 y campo de más → el resultado tal cual; `POST /informes/7/notificaciones` con `{"canal":"SMS"}` |
| HI | HI-EU-04 a 09 | `null`, `""`, HTML, `{}` ⚠, `{"correcto":true}` ⚠, mensaje en blanco ⚠ → `ErrorComunicacionException` |
| HI | HI-VL-01 a 03, HI-CJ-01 y 02 | 1, `Long.MAX_VALUE` y -1 en la ruta; canal `null` → `{"canal":null}` ⚠; barras finales en la URL se quitan |
| HI / HU | HI-EU-10 a 12, HU-EU-01 a 03 | servidor parado, URL sin `http://`, hilo interrumpido (se conserva la marca) → `ErrorComunicacionException`; URL o `HttpClient` `null` → `NullPointerException` |
| VT | VT-EU-01 a 18 | `7` → `7`; `␣␣7␣␣` → `7`; `""`, `␣␣␣`, `null` → `""`; canal elegido o `null`; los canales son los del CdU5; éxito en verde, error en rojo; limpiar vacía el número y deja el canal; el botón ejecuta la acción una vez (y sin acción no falla); el botón del desplegable muestra la descripción del canal o «Elija canal» |

---

## 7. Pairwise

### 7.1 SI

**Construcción.** Algoritmo de crecimiento por parámetros (**IPO**), como en el CdU22 y el CdU5:

1. Se ordenan las variables por número de valores y se parte del producto de las dos primeras.
2. Crecimiento horizontal: en cada caso se elige el valor de la variable siguiente que cubre más pares nuevos.
3. Crecimiento vertical: los pares que quedan se meten en casos nuevos.

Un programa auxiliar, que no forma parte del proyecto, ha comprobado los **311 pares**: no falta ninguno. Salen **39 casos**, frente a 8 640 del producto cartesiano. Como los valores inválidos se combinan también entre sí, muchos casos terminan en el primer error que se valida (1.1); por eso cada valor inválido se prueba además solo en each use. Los casos están en `servidor/src/test/resources/cdu7/si-pairwise.csv`.

| Id | C | D | X | E | F | P | G | R | Resultado esperado | Post. |
|---|---|---|---|---|---|---|---|---|---|---|
| SI-PW-01 | C1 | D1 | X1 | E1 | F1 | P1 | G1 | R1 | OK(600111222) | env=1 guard=1 |
| SI-PW-02 | C1 | D2 | X2 | E2 | F2 | P2 | G2 | R2 | INE | env=0 guard=0 |
| SI-PW-03 | C1 | D3 | X3 | E3 | F1 | P3 | G2 | R1 | HCND | env=0 guard=0 |
| SI-PW-04 | C1 | D4 | X4 | E4 | F1 | P2 | G1 | R2 | NI(informe) | env=0 guard=0 |
| SI-PW-05 | C1 | D5 | X1 | E5 | F2 | P3 | G1 | R2 | NI(informe) | env=0 guard=0 |
| SI-PW-06 | C2 | D1 | X2 | E3 | F2 | P1 | G1 | R2 | INE | env=0 guard=0 |
| SI-PW-07 | C2 | D2 | X1 | E4 | F1 | P3 | G2 | R1 | PNE | env=0 guard=0 |
| SI-PW-08 | C2 | D3 | X4 | E1 | F2 | P2 | G2 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-09 | C2 | D4 | X3 | E2 | F2 | P1 | G1 | R1 | HCND | env=0 guard=0 |
| SI-PW-10 | C2 | D5 | X2 | E6 | F1 | P1 | G2 | R1 | INE | env=0 guard=0 |
| SI-PW-11 | C3 | D1 | X3 | E4 | F2 | P2 | G2 | R2 | NI(canal) | env=0 guard=0 |
| SI-PW-12 | C3 | D2 | X4 | E3 | F1 | P1 | G1 | R1 | NI(canal) | env=0 guard=0 |
| SI-PW-13 | C3 | D3 | X1 | E2 | F1 | P3 | G1 | R2 | NI(canal) | env=0 guard=0 |
| SI-PW-14 | C3 | D4 | X2 | E1 | F1 | P3 | G2 | R2 | NI(canal) | env=0 guard=0 |
| SI-PW-15 | C3 | D5 | X3 | E1 | F1 | P2 | G1 | R1 | NI(canal) | env=0 guard=0 |
| SI-PW-16 | C1 | D1 | X4 | E2 | F1 | P3 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-17 | C1 | D2 | X3 | E5 | F1 | P1 | G2 | R1 | HCND | env=0 guard=0 |
| SI-PW-18 | C1 | D3 | X2 | E4 | F1 | P1 | G1 | R1 | INE | env=0 guard=0 |
| SI-PW-19 | C1 | D4 | X1 | E3 | F1 | P2 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-20 | C1 | D5 | X4 | E2 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-21 | C1 | D1 | X1 | E6 | F2 | P2 | G1 | R2 | NI(telefono) ⚠ | env=0 guard=0 |
| SI-PW-22 | C2 | D1 | X1 | E5 | F1 | P2 | G1 | R1 | OK(12345678Z) | env=1 guard=1 |
| SI-PW-23 | C3 | D1 | X1 | E5 | F1 | P1 | G1 | R1 | NI(canal) | env=0 guard=0 |
| SI-PW-24 | C3 | D1 | X1 | E6 | F1 | P3 | G1 | R1 | NI(canal) | env=0 guard=0 |
| SI-PW-25 | C1 | D1 | X1 | E5 | F1 | P1 | G1 | R1 | OK(600111222) | env=1 guard=1 |
| SI-PW-26 | C1 | D1 | X1 | E6 | F1 | P1 | G1 | R1 | OK(600111222) ⚠ | env=1 guard=1 |
| SI-PW-27 | C1 | D2 | X1 | E1 | F1 | P1 | G1 | R1 | OK(600111222) | env=1 guard=1 |
| SI-PW-28 | C1 | D2 | X1 | E6 | F1 | P1 | G1 | R1 | OK(600111222) ⚠ | env=1 guard=1 |
| SI-PW-29 | C1 | D3 | X1 | E5 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-30 | C1 | D3 | X1 | E6 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-31 | C1 | D4 | X1 | E5 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-32 | C1 | D4 | X1 | E6 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-33 | C1 | D5 | X1 | E3 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-34 | C1 | D5 | X1 | E4 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-35 | C1 | D1 | X1 | E6 | F1 | P1 | G1 | R1 | OK(600111222) ⚠ | env=1 guard=1 |
| SI-PW-36 | C1 | D1 | X2 | E5 | F1 | P1 | G1 | R1 | INE | env=0 guard=0 |
| SI-PW-37 | C1 | D1 | X3 | E6 | F1 | P1 | G1 | R1 | HCND | env=0 guard=0 |
| SI-PW-38 | C1 | D1 | X4 | E5 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |
| SI-PW-39 | C1 | D1 | X4 | E6 | F1 | P1 | G1 | R1 | NI(informe) | env=0 guard=0 |

### 7.2 Comprobación con PICT

`docs/testing/CdU7-SI.pict.txt` es el modelo para la herramienta PICT de Microsoft y `CdU7-SI.semilla.txt`, los 39 casos de la tabla. Con `pict CdU7-SI.pict.txt /e:CdU7-SI.semilla.txt`, PICT no debe añadir ningún caso. PICT, por su cuenta, puede dar otro número de casos: lo que se compara es la cobertura de pares.

### 7.3 Resto de unidades

CI, RT, CC y HI tienen una sola variable que decide el resultado o dos con pocas combinaciones útiles; con each use, valores límite y conjetura de errores ya se cubren todos sus valores y todas sus salidas. No se hace pairwise.

---

## 8. Cobertura de decisiones

### 8.1 SI y SM (d1 a d4 de 1.1)

| Id | Objetivo | Entradas | Resultado esperado | Post. |
|---|---|---|---|---|
| SI-DC-01 | Todas las decisiones por el camino normal (SMS) | C1 D1 X1 E1 F1 P1 G1 R1 | OK(600111222) | = SI-EU-01 |
| SI-DC-02 | Aplicación | C2 D2 X1 E4 F1 P2 G1 R1 | OK(12345678Z) | = SI-EU-02 |
| SI-DC-03 | d1 true | C3 | NI(canal) | = SI-EU-05 |
| SM-DC-02 | d4 false | F2 | sin « del …» | = SI-EU-18 |

| Decisión | true | false |
|---|---|---|
| d1 canal null | SI-DC-03 | SI-DC-01 |
| d2 informe sin paciente | SI-MC-02 a 05 | SI-DC-01 |
| d3 hay especialidad | SI-DC-01 | SM-MC-02 y 03 |
| d4 hay fecha | SI-DC-01 | SM-DC-02 |

### 8.2 Resto de unidades

| Unidad | Decisión | true | false |
|---|---|---|---|
| CI | d1 canal SMS | CI-DC-01 = CI-EU-01 | CI-DC-02 = CI-EU-02 |
| RT | d1 número no válido | RT-DC-02 = RT-EU-04 | RT-DC-01 |
| RT | d2 cuerpo no legible | RT-DC-03 = RT-EU-08 | RT-DC-01 |
| RT | d3 cuerpo `null` | no alcanzable: Javalin ya rechaza el cuerpo `null` en d2 (RT-EU-11) | RT-DC-01 |
| RT | d4 correcto | RT-DC-01 = RT-EU-01 | RT-EU-10 |
| CC | d1 texto vacío | CC-DC-02 = CC-EU-05 | CC-DC-01 = CC-EU-01 |
| CC | d2 no es un número | CC-DC-03 = CC-EU-07 | CC-DC-01 |
| CC | d3 número ≤ 0 | CC-DC-04 = CC-EU-10 | CC-DC-01 |
| CC | d4 sin canal | CC-DC-05 = CC-EU-12 | CC-DC-01 |
| CC | d5 respuesta `null` | CC-DC-07 = CC-EU-14 | CC-DC-01 |
| CC | d6 correcto | CC-DC-01 | CC-DC-06 = CC-EU-13 |
| CC | excepción del cliente | CC-DC-08 = CC-EU-15 | CC-DC-01 |
| HI | d1 cuerpo `null` | HI-DC-02 = HI-EU-04 | HI-DC-01 = HI-EU-01 |
| HI | fallo de red | HI-DC-03 = HI-EU-10 | HI-DC-01 |
| VT | d1 texto `null` | VT-EU-05 | VT-EU-01 |

---

## 9. MC/DC

Java evalúa en cortocircuito: en la fila en la que domina una condición, las siguientes no se evalúan («–»).

### 9.1 SI · d2, `informe == null || dni == null || dni.isBlank()`

| Fila | A (informe null) | B (DNI null) | C (DNI en blanco) | Resultado | Domina | Caso |
|---|---|---|---|---|---|---|
| 1 | true | – | – | true | A | SI-MC-05 = SI-EU-09 (X4) |
| 2 | false | true | – | true | B | SI-MC-02 = SI-EU-06 (D3) |
| 3 | false | false | true | true | C | SI-MC-03 = SI-EU-07 (D4) y SI-MC-04 = SI-EU-08 (D5) |
| 4 | false | false | false | false | A, B y C | SI-MC-01 = SI-EU-01 |

### 9.2 SM · d3, `especialidad != null && !especialidad.isBlank()`

| Fila | A (no null) | B (no en blanco) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | false | – | false | A | SM-MC-02 = SI-EU-16 (E2) |
| 2 | true | false | false | B | SM-MC-03 = SI-EU-17 (E3) |
| 3 | true | true | true | A y B | SM-MC-01 = SI-EU-01 |

### 9.3 CC · d1, `texto == null || texto.isBlank()`

| Fila | A (null) | B (en blanco) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | CC-EU-06 (T8) |
| 2 | false | true | true | B | CC-EU-05 (T7) |
| 3 | false | false | false | A y B | CC-EU-01 |

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | VL / CJ | Decisiones | MC/DC |
|---|---|---|---|---|---|---|
| SI | 8 640 | 18 | 39 | — | 3 (= EU) | 5 (= EU) |
| SM / SC | 12 / 2 | — / 2 | — | 7 / 1 | 1 (= EU) | 3 (= EU) |
| CI / CK | 9 / 1 | 9 / 1 | — | — | 2 (= EU) | — |
| RT / RK | 54 / 1 | 13 / 1 | — | 3 CJ | 3 (= EU) | — |
| CC / CK | 273 / 2 | 17 / 2 | — | 3 CJ | 7 (= EU) | 3 (= EU) |
| HI / HU | 27 / 3 | 12 / 3 | — | 3 VL, 2 CJ | 3 (= EU) | — |
| VT | — | 18 | — | — | 1 (= EU) | — |

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4; los inválidos, solos.
- **Pairwise:** los 311 pares de SI.
- **Decisiones:** todas las de SI, SM, CI, RT, CC, HI y VT, con true y false.
- **MC/DC:** las tres decisiones compuestas (informe sin paciente, especialidad y texto del informe en el cliente).
- **Valores límite (pesada):** 60, 61 y 450 caracteres de especialidad; número de informe 0, 1, `Long.MAX_VALUE` y `Long.MAX_VALUE + 1` en el cliente y en la ruta.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **El CdU7 no repite las reglas del CdU5: las hereda.** El aviso pasa por `ServicioNotificacionesImpl.notificar`, así que el mensaje construido aquí tiene que cumplir el máximo de 500 caracteres. De ahí E6 y SM-VL-07: es el punto donde dos casos de uso se tocan (PF-1).
- **Orden de validación.** canal → informe → paciente del informe → (CdU5) dni → asunto → mensaje → paciente → teléfono → pasarela → guardar. Por eso SI-PW-21 da NI(mensaje) antes que NI(telefono) con el código sin corregir.
- **El cliente se fía de que la respuesta esté completa** (PF-2 y PF-3), como pasaba en el CdU5, el CdU19 y el CdU25.
- **`Map.of` no admite `null`** (PF-4): el contrato de `ClienteNotificacionInforme` permite el canal sin elegir y el servidor ya sabe rechazarlo.

---

## 11. Suposiciones del equipo

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| S-1 | Si el número de informe `-1` o `0` se valida en la ruta | Lo decide el servicio de informes (`InformeNoEncontradoException`) | `ServicioInforme.obtenerInforme` ya rechaza `id <= 0`; el cliente ni siquiera lo envía | Aceptada |
| S-2 | Si `+7` es un número de informe válido | Sí, es el 7 | Es lo que admite `Long.parseLong`; no lleva a ningún error | Aceptada |
| S-3 | Si `sms` en minúsculas es un canal | No: 400 PETICION_MAL_FORMADA | El cliente siempre envía el canal en mayúsculas desde el desplegable, como en el CdU5 | Aceptada |
| S-4 | Si se avisa dos veces del mismo informe | Se permite | Puede hacer falta reenviarlo (por ejemplo, por otro canal); queda en el historial del CdU5 | Aceptada |
| PF-1 | Qué hacer si la especialidad es tan larga que el aviso no cabe | Cortarla a 60 caracteres con «...» | El paciente tiene que recibir el aviso; la especialidad completa está en el informe | Aceptada y corregida |

---

## Anexo A. Posibles fallos

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PF-1 | Con una especialidad muy larga, el aviso pasa de 500 caracteres y el CdU5 lo rechaza: el paciente no se entera de que tiene el informe | El aviso se envía con la especialidad cortada | Suposición aceptada (apartado 11) | SI-EU-04; SI-PW-21, 26, 28 y 35; SM-VL-03, 04 y 07 |
| PF-2 | El cliente HTTP devuelve como válido un resultado sin mensaje (`{}`, `{"correcto":true}`, mensaje en blanco) | `ErrorComunicacionException` | `ClienteNotificacionInforme`: la respuesta no es válida | HI-EU-07, 08 y 09 |
| PF-3 | El controlador del cliente muestra `null` o un texto vacío si el resultado no trae mensaje | Error de conexión | El usuario debe saber que no se ha podido avisar | CC-EU-16 y 17, CC-CJ-03 |
| PF-4 | Con el canal `null`, `Map.of` lanza `NullPointerException` | Se envía `{"canal":null}` y responde el servidor | El servidor ya lo rechaza con su mensaje (RT-EU-12) | HI-CJ-01 |

---

## Anexo B. Implementación (fase 2)

- Clases terminadas en `CdU7Test`, en el mismo paquete que la clase probada: `ServicioNotificacionInformeImplCdU7Test`, `ControladorNotificacionInformeCdU7Test` y `RutasNotificacionInformeCdU7Test` (servidor); `ControladorNotificarInformeImplCdU7Test`, `ClienteNotificacionInformeHttpCdU7Test` y `VentanaNotificarInformeCdU7Test` (cliente).
- Agrupación con `@Nested` por criterio; `@ParameterizedTest` con `@CsvSource` o, para el pairwise de SI, `@CsvFileSource` sobre `servidor/src/test/resources/cdu7/si-pairwise.csv`. `@DisplayName` con el identificador del caso.
- Un intérprete (`comprobar`) prepara el escenario a partir de los códigos, ejecuta el caso y comprueba el resultado y la columna Post.
- Dobles manuales, sin Mockito: servicio de informes falso según X, pasarela espía que cuenta los envíos, repositorio que falla según R, servicio falso, cliente HTTP falso, vista falsa y un `HttpServer` del JDK. RT arranca Javalin en un puerto libre.

### JaCoCo en rutas con caracteres no ASCII

Igual que en el CdU22 y el CdU5: si la ruta del proyecto tiene «º» (por ejemplo `3ºINGENIERIA INFORMATICA`), JaCoCo no genera el informe y se salta las reglas sin error. La cobertura del anexo C se midió en una ruta sin caracteres especiales.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Tests nuevos contra el código sin corregir: servidor 94 (86 pasan, 8 fallan); cliente 57 (50 pasan, 7 fallan). Todos los fallos son casos ⚠.

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PF-1 | SI-EU-04; SI-PW-21, 26, 28 y 35; SM-VL-03, 04 y 07 | El CdU5 rechazaba el aviso con «El campo mensaje no puede tener más de 500 caracteres.» |
| PF-2 | HI-EU-07, 08 y 09 | Devolvía `(false, null, null)` o `(true, null, null)` como respuesta válida |
| PF-3 | CC-EU-16 y 17, CC-CJ-03 | Mostraba `ERROR(null)`, `EXITO(null)` o `EXITO(␣)` y limpiaba el formulario |
| PF-4 | HI-CJ-01 | `NullPointerException` al preparar el cuerpo |

SM-VL-03 y 04 tenían además una errata en el oráculo (49 letras en lugar de 57); se corrigió el test, sin cambiar el caso. Al ejecutar con el Javalin real del proyecto, RT-EU-11 (cuerpo `null`) devolvía PETICION_MAL_FORMADA y no «El campo canal es obligatorio.»: el oráculo suponía que Javalin entrega `null` al controlador. Se corrigió el oráculo, porque las dos respuestas son un 400 que rechaza la petición.

### Fallos corregidos

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PF-1 | Suposición aceptada | `ServicioNotificacionInformeImpl.mensaje` corta la especialidad de más de 60 caracteres a 57 y «...» (`MAXIMO_ESPECIALIDAD`) | Los 8 de PF-1 |
| PF-2 | Contrato de `ClienteNotificacionInforme` | `ClienteNotificacionInformeHttp` lanza `ErrorComunicacionException` si el resultado es `null` o no trae mensaje | HI-EU-07, 08 y 09 |
| PF-3 | El usuario debe ver un error | `ControladorNotificarInformeImpl` muestra el error de conexión si el resultado no trae mensaje | CC-EU-16 y 17, CC-CJ-03 |
| PF-4 | Contrato de `ClienteNotificacionInforme` | El cuerpo se prepara con un `LinkedHashMap`, que admite `null` | HI-CJ-01 |

Las entradas y los oráculos de los tests no se han cambiado (salvo la errata indicada).

### Fallos sin corregir: tests desactivados

Ninguno.

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| SM | nueva: especialidad de más de 60 | SM-VL-03 | SM-VL-02 |
| HI | d1 pasa a «resultado null o sin mensaje» | HI-EU-04, 07, 08 y 09 | HI-EU-01 |
| CC | d5 pasa a «resultado null o sin mensaje» | CC-EU-14, 16 y 17, CC-CJ-03 | CC-DC-01 |

### Surefire (segunda ejecución)

| Clase nueva | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| `ServicioNotificacionInformeImplCdU7Test` | 67 | 67 | 0 | 0 |
| `ControladorNotificacionInformeCdU7Test` | 10 | 10 | 0 | 0 |
| `RutasNotificacionInformeCdU7Test` | 17 | 17 | 0 | 0 |
| `ControladorNotificarInformeImplCdU7Test` | 22 | 22 | 0 | 0 |
| `ClienteNotificacionInformeHttpCdU7Test` | 20 | 20 | 0 | 0 |
| `VentanaNotificarInformeCdU7Test` | 18 | 18 | 0 | 0 |

En total, 94 tests nuevos en el servidor y 60 en el cliente (los 3 de VT-EU-16 a 18 se añadieron tras la primera ejecución para cubrir la celda del canal), sin fallos. El resto de tests de los dos módulos sigue pasando.

### JaCoCo (segunda ejecución)

| Módulo | Clase | LINE | BRANCH | Regla (75 % LINE del equipo) |
|---|---|---|---|---|
| servidor | `ServicioNotificacionInformeImpl` (crítica) | 22/22 (100 %) | 16/16 (100 %) | cumple |
| servidor | `ControladorNotificacionInforme` | 18/18 (100 %) | 2/2 (100 %) | cumple |
| servidor | `RutasNotificacionInforme` | 19/19 (100 %) | 3/4 (75 %) | cumple |
| cliente | `ControladorNotificarInformeImpl` (crítica) | 31/31 (100 %) | 16/16 (100 %) | cumple |
| cliente | `ClienteNotificacionInformeHttp` | 30/30 (100 %) | 6/6 (100 %) | cumple |
| cliente | `VentanaNotificarInforme` (con su celda) | 41/41 (100 %) | 5/6 (83 %) | cumple |

La rama que falta en la ventana es la celda vacía de la lista desplegable abierta, que solo existe al abrirla con el ratón (apartado 2). En `RutasNotificacionInforme` falta la rama `peticion == null`, que no se alcanza porque Javalin rechaza antes el cuerpo `null`; se mantiene como defensa.
