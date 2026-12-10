# CdU32 · Generar informes operativos: diseño de las pruebas

Requisito: RF-23. El personal administrativo genera informes operativos sobre la ocupación de las agendas, los tiempos de espera y las cancelaciones.
Metodología: ISO II, T.4 Gestión de Testing, con `CdU34-diseno-pruebas.md` como referencia. Las reglas son las de la decisión D-029.

**Unidades:**
- **Servicio:** `SV` validación de las fechas, `SO` ocupación de las agendas, `SE` tiempos de espera, `SC` cancelaciones (`ServicioInformesOperativosImpl`).
- **Servidor:** `CI` controlador.
- **Cliente:** `HI` cliente HTTP, `FI` formato del texto, `CG` controlador, `VI` ventana.

---

## 1. Pseudocódigo

```
generar(textoDesde, textoHasta)
    d1: si una fecha es null o está en blanco -> "La fecha X es obligatoria."
    d2: si no es aaaa-mm-dd (recortada) -> "La fecha X no tiene el formato aaaa-mm-dd: ..."
    d3: si desde > hasta -> "La fecha desde no puede ser posterior a la fecha hasta."
    d4: si el periodo pasa de 366 días -> "El periodo no puede pasar de 366 días."
    citas <- todas las citas cuyo día está en [desde, hasta]

    ocupación: para cada día y cada agenda de ese día
        huecos <- minutos de la franja / duración de una cita (30 por defecto, CdU33), hacia abajo
        ocupados <- mín(huecos, citas no canceladas que caben en la franja y la sala)   [d5: cancelada]
        porcentaje <- d6: huecos = 0 ? 0 : 100 · ocupados / huecos, con un decimal
        orden por día, sala y médico

    espera: para cada cita no cancelada
        d7: sin solicitud, solicitud sin fecha o cita sin fecha -> cuenta como "sin fecha"
        si no: días entre la fecha de la solicitud y el día de la cita (mínimo 0)
        media con un decimal, mínimo y máximo; todo 0 si no hay ninguna

    cancelaciones: canceladas / citas del periodo (d6), con un decimal
        motivos: de las cancelaciones de citas del periodo                 [d8: sin cita o sin fecha -> se ignora]
        motivo recortado; null o en blanco -> "Sin motivo"                 [d9]
        orden: de más a menos veces; si empatan, alfabético
```

---

## 2. Unidades de prueba

| Unidad | Clase de prueba | Técnicas |
|---|---|---|
| SV, SO, SE, SC | `ServicioInformesOperativosImplCdU32Test` | Clases de equivalencia, valores límite, each use, producto cartesiano, decisiones, MC/DC, conjetura de errores |
| CI | `ControladorInformesOperativosCdU32Test` | Each use (una respuesta por resultado del servicio) |
| HI | `ClienteInformesOperativosHttpCdU32Test` | Each use, valores límite, conjetura de errores |
| FI | `FormatoInformeOperativoCdU32Test` | Pairwise, each use, valores límite |
| CG | `ControladorGenerarInformeImplCdU32Test` | Each use, MC/DC |
| VI | `VentanaInformesOperativosCdU32Test` | Clases de equivalencia, each use |
| Rutas | `RutasInformesOperativosTest` | Integración (4 tests) |

**Exclusiones justificadas:**
- `mostrarError` de la ventana abre un diálogo que bloquea el hilo de JavaFX. Se comprueba a mano.
- Los records sin lógica se cubren desde las demás pruebas.

---

## 3. Variables y valores

### 3.1 SV (fechas)
| Variable | Válidos | Inválidos |
|---|---|---|
| Formato de cada fecha | `2026-12-01`, con espacios en los extremos | null, en blanco, `01/12/2026`, `2026-02-30`, `hoy` |
| Relación desde–hasta | mismo día, desde < hasta | desde > hasta |
| Longitud del periodo | 1, 365 y 366 días (2024 es bisiesto) | 367 días |

### 3.2 SO, SE y SC
- **Cita respecto a la agenda:** dentro y activa / cancelada / otra sala / termina después de la franja / otro día.
- **Franja de la agenda:** 29, 30 y 75 minutos y 12 horas (0, 1, 2 y 24 huecos).
- **Estado de la cita (SE):** ASIGNADA, CONFIRMADA, REALIZADA, CANCELADA.
- **Solicitud (SE):** pedida días antes, el mismo día, después de la cita (dato erróneo), sin fecha, no existe.
- **Motivo de cancelación (SC):** con texto, con espacios en los extremos, null, en blanco.

### 3.3 FI (pairwise)
agendas {A0 ninguna, A1 una, A2 dos} · motivos {M0, M1, M2} · espera {E0 sin citas, E1 con citas} · sinFecha {F0, F1}.

### 3.4 CG
Fechas {las dos, falta desde, falta hasta, faltan las dos} · respuesta {K1 correcta, K2 rechazada, K3 null, K4 sin conexión, K5 correcta sin informe}.

---

## 4. Número máximo de casos

| Unidad | Producto cartesiano | Pares | Casos usados |
|---|---|---|---|
| SE (estado × solicitud) | 4 × 5 = 20 | — | 20 (producto cartesiano, SE-PC) |
| FI | 3 × 3 × 2 × 2 = 36 | 37 | 9 (pairwise, FI-PW) |
| CG | 4 × 5 = 20 | — | 9 (each use y MC/DC: si faltan fechas, la respuesta no influye) |

---

## 5. Casos de prueba

### 5.1 SV
- **SV-EU-01 a SV-EU-09:** each use de las clases del apartado 3.1. Cada inválido comprueba su mensaje exacto.
- **SV-VL-01 a SV-VL-05:** un día, 365, 366 (bisiesto) y 367 días, y desde un día después de hasta.
- **SV-EU-10:** constructor sin cada uno de los cuatro repositorios.

### 5.2 SO
- **SO-EU-01:** sin agendas, 0 de 0 y 0 % (sin dividir por cero).
- **SO-EU-02:** de las cinco citas del apartado 3.2 solo cuenta la activa que está dentro: 1 de 4 (25 %).
- **SO-VL-01 a SO-VL-04:** huecos de franjas de 29, 30 y 75 minutos y de 12 horas.
- **SO-VL-05 a SO-VL-08:** redondeo 0, 33,3, 66,7 y 100 %.
- **SO-EU-03:** agendas del día anterior, primer día, último día y día siguiente.
- **SO-EU-04:** orden por día, sala (sin distinguir mayúsculas) y médico, con el total.
- **SO-EU-05:** con citas de 20 minutos configuradas en el CdU33 (D-026), una franja de una hora tiene 3 huecos.
- **SO-CE-01:** dos citas a la misma hora no hacen pasar del 100 %.

### 5.3 SE
- **SE-PC-01 a SE-PC-20:** producto cartesiano estado × solicitud. Oráculo:
  - cita cancelada → no cuenta;
  - sin fecha o sin solicitud → «sin fecha»;
  - antes → 10 días;
  - mismo día o después → 0.
- **SE-EU-01:** 2, 5 y 6 días → media 4,3, mínimo 2, máximo 6.
- **SE-EU-02:** sin citas, todo 0.
- **SE-MC-01, SE-MC-02:** ver apartado 7.

### 5.4 SC
- **SC-EU-01:** sin citas, 0 de 0 y 0 %.
- **SC-EU-02:** 1 cancelada de 3 → 33,3 %.
- **SC-EU-03:** motivos agrupados, «Sin motivo», orden por veces y alfabético.
- **SC-VL-01:** cancelaciones de citas del día anterior, primer día, último día y día siguiente.
- **SC-CE-01:** cancelación sin cita o sin fecha.
- **SC-CE-02:** generar no cambia ningún dato y da siempre el mismo informe.

### 5.5 Cliente
- **HI:**
  - HI-EU-01: GET con las dos fechas en la URL, leyendo fechas y horas `09:00:00` y `09:00`.
  - HI-EU-02, HI-EU-03: 400 y 500 llegan como resultado.
  - HI-VL-01: periodo de un día.
  - HI-CE-01 a HI-CE-08: sin fechas, respuesta vacía, `null` o HTML, sin red, interrupción, URL mal escrita o con barras finales, constructores.
- **FI:**
  - FI-PW-01 a FI-PW-09.
  - FI-EU-01: texto completo exacto.
  - FI-VL-01 a FI-VL-04: porcentajes con coma, incluido el redondeo de 66,66.
  - FI-EU-02: espera null en el JSON.
- **CG:**
  - CG-MC-01 a CG-MC-03 y CG-EU-01 (= CG-MC-04).
  - CG-EU-02 a CG-EU-05: rechazada, sin informe, null, sin conexión.
  - CG-EU-06: constructores.
- **VI:**
  - VI-EU-01 a VI-EU-07: fechas dd/mm/aaaa (normal, con espacios, 29/02 bisiesto y no bisiesto, ISO, sin cero, vacía).
  - VI-EU-08: mostrar y limpiar.
  - VI-EU-09: área no editable y botón.

---

## 6. Cobertura de decisiones

| Decisión | Verdadero | Falso |
|---|---|---|
| d1 fecha null o en blanco | SV-EU-03, SV-EU-04, SV-EU-05 | SV-EU-01 |
| d2 formato | SV-EU-06, SV-EU-07, SV-EU-09 | SV-EU-01 |
| d3 desde > hasta | SV-EU-08, SV-VL-05 | SV-VL-01 |
| d4 más de 366 días | SV-VL-04 | SV-VL-03 |
| d5 cita cancelada (ocupación) | SO-EU-02 | SO-EU-02 |
| d6 total 0 (porcentajes) | SO-EU-01, SC-EU-01 | SO-EU-02, SC-EU-02 |
| d7 sin fecha (espera) | SE-PC-04, SE-PC-05 | SE-PC-01 |
| d8 cancelación sin cita o sin fecha | SC-CE-01 | SC-EU-02 |
| d9 motivo vacío | SC-EU-03 | SC-EU-03 |
| controlador cliente: faltan fechas | CG-MC-01 a CG-MC-03 | CG-EU-01 |
| controlador cliente: incorrecto o sin informe | CG-EU-02, CG-EU-03 | CG-EU-01 |

---

## 7. MC/DC

**d7:** `idSolicitud == null` (A) `|| solicitud no existe` (B) `|| fechaSolicitud == null` (C) `|| fechaHora == null` (D)

| Id | A | B | C | D | Resultado |
|---|---|---|---|---|---|
| SE-MC-01 | V | – | – | – | sin fecha |
| SE-PC-05 | F | V | – | – | sin fecha |
| SE-PC-04 | F | F | V | – | sin fecha |
| SE-MC-02 | F | F | F | V | sin fecha |
| SE-PC-01 | F | F | F | F | cuenta |

Cada condición cambia ella sola el resultado respecto a SE-PC-01. SE-MC-02 necesita un repositorio simulado (Mockito), porque el de memoria no admite citas sin fecha.

**Controlador del cliente:** `desde == null || hasta == null`

| Id | desde null | hasta null | Resultado |
|---|---|---|---|
| CG-MC-01 | V | F | V |
| CG-MC-02 | F | V | V |
| CG-MC-03 | V | V | V |
| CG-MC-04 (= CG-EU-01) | F | F | F |

---

## 8. Pairwise (FI)
El modelo `CdU32-FI.pict.txt` tiene 36 combinaciones y 37 pares. Los 9 casos de `cliente/src/test/resources/cdu32/fi-pairwise.csv` (semilla `CdU32-FI.semilla.txt`) cubren todos los pares.

---

## 9. Anexo A · Posibles fallos (conjetura de errores)

| Id | Fallo que se busca | Resultado |
|---|---|---|
| SO-EU-01, SC-EU-01 | Dividir por cero sin agendas o sin citas | No falla |
| SO-CE-01 | Pasar del 100 % con datos erróneos | No falla |
| SE-PC-03 | Espera negativa si la cita es anterior a la solicitud | No falla (cuenta 0) |
| SC-EU-03 | Contar como motivos distintos el mismo texto con espacios | No falla |
| SC-CE-01 | Error con una cancelación incompleta | No falla |
| SC-CE-02 | Que generar el informe cambie algún dato | No falla |
| HI-EU-01 | No leer horas sin segundos (`11:00`) | No falla |
| VI-EU-04 | Aceptar el 29/02 de un año no bisiesto | No falla (formato estricto) |

---

## 10. Anexo C · Resultados de la ejecución

| Clase | Casos | Resultado |
|---|---|---|
| `ServicioInformesOperativosImplCdU32Test` | 59 | Pasan |
| `ControladorInformesOperativosCdU32Test` | 4 | Pasan |
| `ClienteInformesOperativosHttpCdU32Test` | 12 | Pasan |
| `FormatoInformeOperativoCdU32Test` | 15 | Pasan |
| `ControladorGenerarInformeImplCdU32Test` | 9 | Pasan |
| `VentanaInformesOperativosCdU32Test` | 9 | Se ejecutan con `mvn verify` (necesitan JavaFX) |
| `RutasInformesOperativosTest` (integración) | 4 | Se ejecutan con `mvn verify` (arrancan el servidor) |

Total: 108 casos del CdU32 más 4 de integración. Fallos encontrados: ninguno.

`mvn verify` → BUILD SUCCESS · cobertura de líneas: servidor 89 %, cliente 88 %.

| Clase | Líneas | Ramas | Qué queda sin cubrir |
|---|---|---|---|
| `ServicioInformesOperativosImpl` | 100 % | 100 % | — |
| `ControladorInformesOperativos`, `RutasInformesOperativos` | 100 % | sin ramas | — |
| `InformeOperativo` (servidor) | 100 % | 50 % | Listas null en el constructor del record: el servicio nunca las crea null |
| `ControladorGenerarInformeImpl`, `FormatoInformeOperativo` | 100 % | 100 % | — |
| `ClienteInformesOperativosHttp` | 93 % | 100 % | El constructor que crea el `HttpClient` real (los tests usan el falso) |
| `VentanaInformesOperativos` | 89 % | 83 % | `mostrarError` (diálogo, excluido en el apartado 2) |
| `VentanaInformesOperativos.ConversorFecha` | 0 % | 0 % | Solo se usa al elegir la fecha en el calendario desplegable; los tests escriben la fecha, que es lo que lee la ventana |
