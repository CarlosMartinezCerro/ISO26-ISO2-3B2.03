package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · VentanaSolicitarCambioCita")
class VentanaSolicitarCambioCitaCdU3Test {

    private VentanaSolicitarCambioCita ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaSolicitarCambioCita::new);
    }

    @Nested
    @DisplayName("VA · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-PW-01 a VA-PW-12")
        @CsvFileSource(resources = "/cdu3/ventana-pairwise.csv", delimiter = '|',
                numLinesToSkip = 1)
        void obtenerDatosPairwise(String id, String dni, String motivo, String fecha, String hora)
                throws Exception {
            DatosCambioCita datos = enHiloFx(() -> {
                rellenar(dni, motivo, fecha, hora);
                return ventana.obtenerDatos();
            });
            boolean valido = dni.equals("VALIDO") && motivo.equals("VALIDO")
                    && (fecha.equals("DATEPICKER") || fecha.equals("TEXTO_VALIDO"))
                    && hora.equals("OK");
            if (valido) {
                assertEquals(new DatosCambioCita("12345678Z",
                        LocalDate.of(2026, 12, 3).atTime(9, 30), "Motivo"), datos, id);
            } else {
                assertNull(datos, id);
            }
        }
    }

    @Nested
    @DisplayName("VA · Valores límite y conjetura de errores")
    class LimitesYErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VA-VL/PF · Formatos de fecha y hora")
        @CsvFileSource(resources = "/cdu3/ventana-limites.csv", delimiter = '|',
                numLinesToSkip = 1)
        void formatos(String id, String fecha, String hora, String esperado) throws Exception {
            DatosCambioCita datos = enHiloFx(() -> {
                rellenar("VALIDO", "VALIDO", fecha, hora);
                return ventana.obtenerDatos();
            });
            if (esperado.equals("DATOS")) {
                assertEquals(new DatosCambioCita("12345678Z",
                        LocalDate.of(2028, 2, 29).atTime(23, 59), "Motivo"), datos, id);
            } else {
                assertNull(datos, id);
            }
        }
    }

    @Nested
    @DisplayName("VM · Mostrar citas")
    class MostrarCitas {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VM-EU-01..02 · Sustituir citas y limpiar selección")
        @CsvFileSource(resources = "/cdu3/ventana-mostrar-citas.csv", delimiter = '|',
                numLinesToSkip = 1)
        void mostrarCitas(String id, String escenario) throws Exception {
            List<CitaPaciente> recibidas = escenario.equals("VACIA")
                    ? List.of()
                    : List.of(cita("CITA-1"), cita("CITA-2"));
            int tamano = enHiloFx(() -> {
                ventana.mostrarCitas(List.of(cita("ANTERIOR")));
                ComboBox<CitaPaciente> combo = comboCitas();
                combo.getSelectionModel().select(0);
                ventana.mostrarCitas(recibidas);
                assertNull(combo.getValue(), id);
                return combo.getItems().size();
            });
            assertEquals(recibidas.size(), tamano, id);
        }
    }

    @Nested
    @DisplayName("VB/VS · Acciones de botones")
    class Botones {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VB/VS-EU · Ejecutar acción asociada")
        @CsvFileSource(resources = "/cdu3/ventana-botones.csv", delimiter = '|',
                numLinesToSkip = 1)
        void callbackUnaVez(String id, String boton) throws Exception {
            int[] cargar = {0};
            int[] solicitar = {0};
            enHiloFx(() -> {
                ventana.alPulsarCargar(() -> cargar[0]++);
                ventana.alPulsarSolicitar(() -> solicitar[0]++);
                Button objetivo = (Button) ventana.lookup(
                        boton.equals("CARGAR") ? "#botonCargarCitas" : "#botonSolicitarCambio");
                objetivo.fire();
                return null;
            });
            assertEquals(boton.equals("CARGAR") ? 1 : 0, cargar[0], id);
            assertEquals(boton.equals("SOLICITAR") ? 1 : 0, solicitar[0], id);
        }
    }

    private void rellenar(String dni, String motivo, String fecha, String hora) {
        TextField campoDni = (TextField) ventana.lookup("#dniPaciente");
        TextArea campoMotivo = (TextArea) ventana.lookup("#motivoCambio");
        DatePicker campoFecha = (DatePicker) ventana.lookup("#fechaPropuesta");
        TextField campoHora = (TextField) ventana.lookup("#horaPropuesta");

        campoDni.setText(dni.equals("VALIDO") ? " 12345678Z " : "   ");
        campoMotivo.setText(motivo.equals("VALIDO") ? " Motivo " : "   ");
        switch (fecha) {
            case "DATEPICKER" -> {
                campoFecha.setValue(LocalDate.of(2026, 12, 3));
                campoFecha.getEditor().setText("");
            }
            case "TEXTO_VALIDO" -> {
                campoFecha.setValue(null);
                campoFecha.getEditor().setText("3/12/2026");
            }
            case "IMPOSIBLE" -> {
                campoFecha.setValue(null);
                campoFecha.getEditor().setText("31/02/2027");
            }
            case "AUSENTE", "NULA" -> {
                campoFecha.setValue(null);
                campoFecha.getEditor().setText("");
            }
            case "BISIESTA" -> {
                campoFecha.setValue(null);
                campoFecha.getEditor().setText("29/02/2028");
            }
            default -> throw new IllegalArgumentException(fecha);
        }
        campoHora.setText(switch (hora) {
            case "OK" -> "9:30";
            case "EXTREMO" -> "23:59";
            case "MALFORMADA" -> "9.30";
            case "HORA_24" -> "24:00";
            case "AUSENTE", "NULA" -> " ";
            default -> throw new IllegalArgumentException(hora);
        });
    }

    @SuppressWarnings("unchecked")
    private ComboBox<CitaPaciente> comboCitas() {
        return (ComboBox<CitaPaciente>) ventana.lookup("#citasDisponibles");
    }

    private static CitaPaciente cita(String id) {
        return new CitaPaciente(id, "SOL-1", "12345678Z", "TAC",
                LocalDateTime.of(2026, 12, 3, 9, 30), "SALA-1", "ASIGNADA");
    }

    private static <T> T enHiloFx(Supplier<T> accion) throws Exception {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.get());
            } catch (RuntimeException | AssertionError error) {
                resultado.completeExceptionally(error);
            }
        });
        return resultado.get(10, TimeUnit.SECONDS);
    }
}
