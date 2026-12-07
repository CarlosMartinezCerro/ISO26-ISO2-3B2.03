package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU26, unidades VA, VT, VM, CF y CT. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link VentanaReprogramarCitaTest}.
 * El formato de las fechas escritas a mano es el del conversor del selector, que depende del idioma:
 * se fija es-ES mientras duran estos tests (SU-3). Si no hay pantalla, los tests se omiten.
 */
@DisplayName("CdU26 · VentanaReprogramarCita")
class VentanaReprogramarCitaCdU26Test {

    private static final CitaPaciente CITA = new CitaPaciente("CITA-SOL-001", "SOL-001", "FICTICIO-001",
            "Radiografía", LocalDateTime.of(2026, 11, 18, 9, 30), "SALA-RX-1", "CONFIRMADA");
    private static final String[] HORAS = {"09:30", "9:30", "0:00", "23:59", "24:00", "9 y media", "",
            " 9:30 ", "12:60"};
    /** Hora que debe leerse; null en las que deben rechazarse. */
    private static final LocalTime[] HORAS_ESPERADAS = {LocalTime.of(9, 30), LocalTime.of(9, 30),
            LocalTime.MIDNIGHT, LocalTime.of(23, 59), null, null, null, LocalTime.of(9, 30), null};
    private static final String[] MOTIVOS = {"Avería", " Avería ", "", " "};
    private static Locale idiomaAnterior;

    private VentanaReprogramarCita ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        idiomaAnterior = Locale.getDefault(Locale.Category.FORMAT);
        Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("es-ES"));
        JavaFxEnTests.arrancarOOmitir();
    }

    @AfterAll
    static void restaurarIdioma() {
        Locale.setDefault(Locale.Category.FORMAT, idiomaAnterior);
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(() -> {
            VentanaReprogramarCita nueva = new VentanaReprogramarCita();
            nueva.mostrarCitas(List.of(CITA));
            return nueva;
        });
    }

    @Nested
    @DisplayName("VA, VT y VM · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-EU-02 a VA-EU-05: datos válidos")
        @CsvSource(delimiter = '|', value = {
                "VA-EU-02 = VA-DC-03 = VA-MC-05 | S1 W2 H1 M1 | DATOS",
                "VA-EU-03 | S1 W7 H2 M1 | DATOS",
                "VA-EU-04 | S1 W8 H3 M2 | DATOS",
                "VA-EU-05 | S1 W1 H4 M1 | DATOS"})
        void datosValidosEachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("CdU6-VA-01: el canal de notificación es obligatorio")
        void canalObligatorio() throws Exception {
            DatosReprogramacionCita datos = enHiloFx(() -> {
                tabla().getSelectionModel().select(0);
                escribirFecha("W1");
                ((TextField) ventana.lookup("#campoHora")).setText("09:30");
                ((TextField) ventana.lookup("#campoMotivo")).setText("Avería");
                return ventana.obtenerDatos();
            });
            assertNull(datos);
        }

        @Test
        @DisplayName("CdU6-VA-02: el canal Aplicación queda en los datos enviados")
        void canalAplicacionSeleccionado() throws Exception {
            DatosReprogramacionCita datos = enHiloFx(() -> {
                tabla().getSelectionModel().select(0);
                escribirFecha("W1");
                ((TextField) ventana.lookup("#campoHora")).setText("09:30");
                ((TextField) ventana.lookup("#campoMotivo")).setText("Avería");
                ((ComboBox<CanalNotificacion>) ventana.lookup("#campoCanal")).getSelectionModel()
                        .select(CanalNotificacion.APLICACION);
                return ventana.obtenerDatos();
            });
            assertEquals(CanalNotificacion.APLICACION, datos.canal());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-EU-15 y VA-EU-16: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "VA-EU-15 | S1 W1 H9 M1 | NULO",
                "VA-EU-16 = VA-MC-03 | S1 W1 H1 M3 | NULO"})
        void unValorInvalidoEachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-1: fechas imposibles")
        @CsvSource(delimiter = '|', value = {
                "VA-EU-09 | S1 W5 H1 M1 | NULO",
                "VA-EU-10 | S1 W6 H1 M1 | NULO",
                "VA-EU-11 | S1 W9 H1 M1 | NULO"})
        void posibleFalloPx1EachUse(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("VA-EU-12 · Posible fallo PX-8: hora 24:00")
        void posibleFalloPx8EachUse() throws Exception {
            comprobar("VA-EU-12", "S1 W1 H5 M1", "NULO");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VT-EU-01 y VT-EU-03: texto de búsqueda")
        @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
                "VT-EU-01 | FICTICIO-001 | FICTICIO-001",
                "VT-EU-03 | \"\" | \"\""})
        void textoDeBusquedaEachUse(String id, String texto, String esperado) throws Exception {
            String leido = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoBusqueda")).setText(texto);
                return ventana.obtenerTextoBusqueda();
            });

            assertEquals(esperado, leido, id);
        }

        @Test
        @DisplayName("CF-EU-01 = CF-DC-01 = CF-MC-01: texto null")
        void textoNuloEachUse() throws Exception {
            assertNull(convertir(null));
        }

        @Test
        @DisplayName("CF-EU-02: texto vacío")
        void textoVacioEachUse() throws Exception {
            assertNull(convertir(""));
        }

        @Test
        @DisplayName("CF-EU-03 = CF-MC-02: texto en blanco")
        void textoEnBlancoEachUse() throws Exception {
            assertNull(convertir("   "));
        }

        @Test
        @DisplayName("CF-EU-04 = CF-DC-02 = CF-MC-03: texto válido")
        void textoValidoEachUse() throws Exception {
            assertEquals(LocalDate.of(2026, 12, 1), convertir("01/12/2026"));
        }

        @Test
        @DisplayName("CF-EU-05: texto válido con espacios")
        void textoValidoConEspaciosEachUse() throws Exception {
            assertEquals(LocalDate.of(2026, 12, 1), convertir(" 01/12/2026 "));
        }

        @Test
        @DisplayName("CF-EU-06: texto mal escrito")
        void textoMalEscritoEachUse() throws Exception {
            assertNull(convertir("01-12-2026"));
        }

        @Test
        @DisplayName("CF-EU-07 · Posible fallo PX-1: fecha imposible")
        void posibleFalloPx1EnElConversorEachUse() throws Exception {
            assertNull(convertir("31/02/2027"));
        }

        @Test
        @DisplayName("CT-EU-01 = CT-DC-01: fecha null")
        void fechaNulaEachUse() throws Exception {
            assertEquals("", enHiloFx(() -> fecha().getConverter().toString(null)));
        }

        @Test
        @DisplayName("CT-EU-02 = CT-DC-02: fecha presente")
        void fechaPresenteEachUse() throws Exception {
            assertEquals("01/12/2026", enHiloFx(() -> fecha().getConverter().toString(LocalDate.of(2026, 12, 1))));
        }

        @Test
        @DisplayName("VM-EU-01: lista vacía")
        void listaVacia() throws Exception {
            int filas = enHiloFx(() -> {
                ventana.mostrarCitas(List.of());
                return tabla().getItems().size();
            });

            assertEquals(0, filas);
        }

        @Test
        @DisplayName("VM-EU-03: dos citas; minutos de una cifra")
        void dosCitasConMinutosDeUnaCifra() throws Exception {
            CitaPaciente otra = new CitaPaciente("CITA-SOL-002", "SOL-002", "FICTICIO-001", "TAC",
                    LocalDateTime.of(2026, 12, 1, 9, 5), "SALA-RX-2", "ASIGNADA");
            List<Object> fila = enHiloFx(() -> {
                ventana.mostrarCitas(List.of(CITA, otra));
                return tabla().getColumns().stream().<Object>map(columna -> columna.getCellData(1)).toList();
            });

            assertEquals(List.of("CITA-SOL-002", "FICTICIO-001", "TAC", "01/12/2026 09:05", "SALA-RX-2",
                    "ASIGNADA"), fila);
            assertEquals(2, enHiloFx(() -> tabla().getItems().size()));
        }
    }

    @Nested
    @DisplayName("VA · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-PW-01 a VA-PW-81")
        @CsvFileSource(resources = "/cdu26/va-pairwise.csv", delimiter = '|')
        void paresPairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-1: fechas imposibles")
        @CsvFileSource(resources = "/cdu26/va-pairwise-px1.csv", delimiter = '|')
        void posibleFalloPx1Pairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-8: hora 24:00 (con PX-1 en VA-PW-41, 50 y 77)")
        @CsvFileSource(resources = "/cdu26/va-pairwise-px8.csv", delimiter = '|')
        void posibleFalloPx8Pairwise(String id, String entradas, String esperado) throws Exception {
            comprobar(id, entradas, esperado);
        }
    }

    /** Entradas en el orden selección, fecha, hora y motivo (apartado 4.10). */
    private void comprobar(String id, String entradas, String esperado) throws Exception {
        String[] codigos = entradas.trim().split(" ");
        DatosReprogramacionCita datos = enHiloFx(() -> {
            if (codigos[0].equals("S1")) {
                tabla().getSelectionModel().select(0);
            } else {
                tabla().getSelectionModel().clearSelection();
            }
            escribirFecha(codigos[1]);
            ((TextField) ventana.lookup("#campoHora")).setText(HORAS[indice(codigos[2])]);
            ((TextField) ventana.lookup("#campoMotivo")).setText(MOTIVOS[indice(codigos[3])]);
            ((ComboBox<CanalNotificacion>) ventana.lookup("#campoCanal")).getSelectionModel()
                    .select(CanalNotificacion.SMS);
            return ventana.obtenerDatos();
        });

        if (esperado.equals("NULO")) {
            assertNull(datos, id);
        } else {
            LocalDate fecha = switch (codigos[1]) {
                case "W7" -> LocalDate.of(2028, 2, 29);
                case "W8" -> LocalDate.of(2027, 4, 30);
                default -> LocalDate.of(2026, 12, 1);
            };
            assertEquals(new DatosReprogramacionCita("CITA-SOL-001",
                    fecha.atTime(HORAS_ESPERADAS[indice(codigos[2])]), "Avería", CanalNotificacion.SMS), datos, id);
        }
    }

    /** W1 se elige en el selector; el resto se escribe en el editor sin pulsar Intro. */
    private void escribirFecha(String codigo) {
        DatePicker campo = (DatePicker) ventana.lookup("#campoFecha");
        switch (codigo) {
            case "W1" -> campo.setValue(LocalDate.of(2026, 12, 1));
            case "W2" -> campo.getEditor().setText(campo.getConverter().toString(LocalDate.of(2026, 12, 1)));
            case "W3" -> campo.getEditor().setText("");
            case "W4" -> campo.getEditor().setText("mañana");
            case "W5" -> campo.getEditor().setText(fechaEscrita(campo, "31", "02", "2027"));
            case "W6" -> campo.getEditor().setText(fechaEscrita(campo, "29", "02", "2027"));
            case "W7" -> campo.getEditor().setText(fechaEscrita(campo, "29", "02", "2028"));
            case "W8" -> campo.getEditor().setText(fechaEscrita(campo, "30", "04", "2027"));
            default -> campo.getEditor().setText(fechaEscrita(campo, "31", "04", "2027"));
        }
    }

    /**
     * Escribe un día, un mes y un año con el formato del conversor, aunque la fecha no exista:
     * se formatea el 22/11/1999 y se sustituye cada parte.
     */
    private static String fechaEscrita(DatePicker campo, String dia, String mes, String anio) {
        return campo.getConverter().toString(LocalDate.of(1999, 11, 22))
                .replace("1999", anio).replace("22", dia).replace("11", mes);
    }

    /** CF: el conversor del selector (unidad añadida al corregir PX-1). */
    private LocalDate convertir(String texto) throws Exception {
        return enHiloFx(() -> fecha().getConverter().fromString(texto));
    }

    private DatePicker fecha() {
        return (DatePicker) ventana.lookup("#campoFecha");
    }

    private static int indice(String codigo) {
        return Integer.parseInt(codigo.substring(1)) - 1;
    }

    @SuppressWarnings("unchecked")
    private TableView<CitaPaciente> tabla() {
        return (TableView<CitaPaciente>) ventana.lookup("#tablaCitas");
    }

    /** Ejecuta la acción en el hilo de JavaFX y espera su resultado. */
    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (RuntimeException | AssertionError e) {
                resultado.completeExceptionally(e);
            }
        });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
