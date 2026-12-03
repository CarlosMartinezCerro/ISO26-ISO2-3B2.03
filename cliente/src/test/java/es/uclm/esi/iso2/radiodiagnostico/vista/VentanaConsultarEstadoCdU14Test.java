package es.uclm.esi.iso2.radiodiagnostico.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudMedico;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU14, unidades VF, VD, VE, VS, VG, VB, CF y CT. Diseño: docs/testing/CdU14-diseno-pruebas.md.
 * El conversor de fecha es dd/MM/yyyy fijo, así que no hace falta fijar el idioma.
 * Si no hay pantalla, los tests se omiten. Datos ficticios (RGPD).
 */
@DisplayName("CdU14 · VentanaConsultarEstado")
class VentanaConsultarEstadoCdU14Test {

    private static final String[] FECHAS = {null, "01/12/2026", "", "mañana", "31/02/2027", "29/02/2027",
            "29/02/2028", "30/04/2027", "31/04/2027", "01/01/10000"};
    private static final SolicitudMedico SOLICITUD = new SolicitudMedico("REP-1-1", "SEGUIMIENTO", "FICTICIO-001",
            "Ecografía", "ORDINARIO", LocalDate.of(2026, 12, 15), "PENDIENTE");
    private static final CitaPaciente CITA = new CitaPaciente("A2", "SOL-A2", "FICTICIO-001", "Radiografía",
            LocalDateTime.of(2026, 12, 1, 8, 0), "SALA-RX-1", "ASIGNADA");

    private VentanaConsultarEstado ventana;

    @BeforeAll
    static void arrancarJavaFx() {
        JavaFxEnTests.arrancarOOmitir();
    }

    @BeforeEach
    void crearVentana() throws Exception {
        ventana = enHiloFx(VentanaConsultarEstado::new);
    }

    @Nested
    @DisplayName("VD, VE, VS, VG, VB, CF y CT · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VD-EU-01 a VD-EU-03")
        @CsvSource(delimiter = '|', ignoreLeadingAndTrailingWhitespace = false, value = {
                "VD-EU-01|00000001R|00000001R",
                "VD-EU-02| 00000001R |00000001R",
                "VD-EU-03|''|''"})
        void dniMedicoEachUse(String id, String texto, String esperado) throws Exception {
            String leido = enHiloFx(() -> {
                ((TextField) ventana.lookup("#campoMedico")).setText(texto);
                return ventana.obtenerDniMedico();
            });

            assertEquals(esperado, leido, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("VE-EU-01 a VE-EU-04")
        @CsvSource(delimiter = '|', value = {
                "VE-EU-01 = VE-DC-01 = VE-MC-01 | Todos | ",
                "VE-EU-02 = VE-DC-02 = VE-MC-02 | PENDIENTE | PENDIENTE",
                "VE-EU-03 | CITADA | CITADA",
                "VE-EU-04 | CANCELADA | CANCELADA"})
        void estadoEachUse(String id, String opcion, String esperado) throws Exception {
            String leido = enHiloFx(() -> {
                estado().setValue(opcion);
                return ventana.obtenerEstado();
            });

            assertEquals(esperado, leido, id);
        }

        @Test
        @DisplayName("VE-EU-01: la opción inicial es Todos")
        void opcionInicial() throws Exception {
            assertEquals(null, enHiloFx(ventana::obtenerEstado));
        }

        @Test
        @DisplayName("VS-EU-01: lista vacía")
        void solicitudesVacia() throws Exception {
            assertEquals(0, (int) enHiloFx(() -> {
                ventana.mostrarSolicitudes(List.of());
                return tabla("#tablaSolicitudes").getItems().size();
            }));
        }

        @Test
        @DisplayName("VB-CdU15-01: habilita cancelar solo una solicitud pendiente seleccionada")
        void habilitaCancelacionParaSolicitudPendiente() throws Exception {
            AtomicInteger cancelaciones = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarCancelarSolicitud(cancelaciones::incrementAndGet);
                ventana.mostrarSolicitudes(List.of(SOLICITUD));
                tabla("#tablaSolicitudes").getSelectionModel().select(0);
                Button cancelar = (Button) ventana.lookup("#botonCancelarSolicitud");
                assertEquals(false, cancelar.isDisabled());
                cancelar.fire();
                assertEquals(1, cancelaciones.get());
                return null;
            });
        }

        @Test
        @DisplayName("VB-CdU15-02: no habilita cancelar sin selección o con solicitud citada")
        void deshabilitaCancelacionSinSeleccionNiParaSolicitudCitada() throws Exception {
            enHiloFx(() -> {
                Button cancelar = (Button) ventana.lookup("#botonCancelarSolicitud");
                assertEquals(true, cancelar.isDisabled());

                SolicitudMedico citada = new SolicitudMedico("REP-1-2", "SEGUIMIENTO", "FICTICIO-001",
                        "Ecografía", "ORDINARIO", LocalDate.of(2026, 12, 15), "CITADA");
                ventana.mostrarSolicitudes(List.of(citada));
                tabla("#tablaSolicitudes").getSelectionModel().select(0);
                assertEquals(true, cancelar.isDisabled());
                return null;
            });
        }

        @Test
        @DisplayName("VB-CdU15-03: bloquea el botón durante la cancelación y lo restaura al terminar")
        void bloqueaYRestauraBotonMientrasCancela() throws Exception {
            enHiloFx(() -> {
                ventana.mostrarSolicitudes(List.of(SOLICITUD));
                tabla("#tablaSolicitudes").getSelectionModel().select(0);
                Button cancelar = (Button) ventana.lookup("#botonCancelarSolicitud");

                ventana.establecerCancelacionEnCurso(true);
                assertEquals(true, cancelar.isDisabled());
                ventana.establecerCancelacionEnCurso(false);
                assertEquals(false, cancelar.isDisabled());
                return null;
            });
        }

        @Test
        @DisplayName("VB-CdU15-04: actualiza el listado mediante la acción registrada")
        void ejecutaAccionDeActualizarSolicitudes() throws Exception {
            AtomicInteger actualizaciones = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alActualizarSolicitudes(actualizaciones::incrementAndGet);
                ventana.actualizarSolicitudes();
                return null;
            });
            assertEquals(1, actualizaciones.get());
        }

        @Test
        @DisplayName("VS-EU-02 = VS-DC-02: una solicitud")
        void unaSolicitud() throws Exception {
            assertEquals(List.of("REP-1-1", "SEGUIMIENTO", "FICTICIO-001", "Ecografía", "ORDINARIO",
                            "15/12/2026", "PENDIENTE"),
                    fila("#tablaSolicitudes", () -> ventana.mostrarSolicitudes(List.of(SOLICITUD)), 0));
        }

        @Test
        @DisplayName("VS-EU-03 = VS-DC-01: sin fecha prevista")
        void solicitudSinFecha() throws Exception {
            SolicitudMedico sinFecha = new SolicitudMedico("REP-1-1", "SEGUIMIENTO", "FICTICIO-001", "Ecografía",
                    "ORDINARIO", null, "PENDIENTE");

            assertEquals(List.of("REP-1-1", "SEGUIMIENTO", "FICTICIO-001", "Ecografía", "ORDINARIO", "",
                            "PENDIENTE"),
                    fila("#tablaSolicitudes", () -> ventana.mostrarSolicitudes(List.of(sinFecha)), 0));
        }

        @Test
        @DisplayName("VG-EU-01: lista vacía")
        void agendaVacia() throws Exception {
            assertEquals(0, (int) enHiloFx(() -> {
                ventana.mostrarAgenda(List.of());
                return tabla("#tablaAgenda").getItems().size();
            }));
        }

        @Test
        @DisplayName("VG-EU-02: una cita")
        void unaCita() throws Exception {
            assertEquals(List.of("01/12/2026 08:00", "SALA-RX-1", "Radiografía", "FICTICIO-001", "ASIGNADA"),
                    fila("#tablaAgenda", () -> ventana.mostrarAgenda(List.of(CITA)), 0));
        }

        @Test
        @DisplayName("VG-EU-03: dos citas; minutos de una cifra")
        void dosCitas() throws Exception {
            CitaPaciente otra = new CitaPaciente("A9", "SOL-A9", "FICTICIO-002", "TAC",
                    LocalDateTime.of(2026, 12, 1, 9, 5), "SALA-RX-2", "CONFIRMADA");

            assertEquals(List.of("01/12/2026 09:05", "SALA-RX-2", "TAC", "FICTICIO-002", "CONFIRMADA"),
                    fila("#tablaAgenda", () -> ventana.mostrarAgenda(List.of(CITA, otra)), 1));
            assertEquals(2, (int) enHiloFx(() -> tabla("#tablaAgenda").getItems().size()));
        }

        @Test
        @DisplayName("VB-EU-01 a VB-EU-03: botones e Intro")
        void botones() throws Exception {
            AtomicInteger solicitudes = new AtomicInteger();
            AtomicInteger agenda = new AtomicInteger();
            enHiloFx(() -> {
                ventana.alPulsarSolicitudes(solicitudes::incrementAndGet);
                ventana.alPulsarAgenda(agenda::incrementAndGet);
                return null;
            });

            enHiloFx(() -> {
                ((Button) ventana.lookup("#botonSolicitudes")).fire();
                return null;
            });
            assertEquals(1, solicitudes.get(), "VB-EU-01");
            enHiloFx(() -> {
                ventana.lookup("#campoMedico").fireEvent(new ActionEvent());
                return null;
            });
            assertEquals(2, solicitudes.get(), "VB-EU-02");
            enHiloFx(() -> {
                ((Button) ventana.lookup("#botonAgenda")).fire();
                return null;
            });
            assertEquals(1, agenda.get(), "VB-EU-03");
            assertEquals(2, solicitudes.get(), "VB-EU-03: solo la acción de agenda");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CF-EU-01 a CF-EU-08")
        @CsvSource(delimiter = '|', ignoreLeadingAndTrailingWhitespace = false, value = {
                "CF-EU-01 = CF-DC-01 = CF-MC-01||",
                "CF-EU-02|''|",
                "CF-EU-03 = CF-MC-02|'   '|",
                "CF-EU-04 = CF-DC-02 = CF-MC-03|01/12/2026|2026-12-01",
                "CF-EU-05| 01/12/2026 |2026-12-01",
                "CF-EU-06|01-12-2026|",
                "CF-EU-07|31/02/2027|",
                "CF-EU-08|01/01/+10000|+10000-01-01"})
        void conversorFromStringEachUse(String id, String texto, String esperado) throws Exception {
            LocalDate leida = enHiloFx(() -> desde().getConverter().fromString(texto));

            assertEquals(esperado == null ? null : LocalDate.parse(esperado), leida, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CT-EU-01 a CT-EU-03")
        @CsvSource(delimiter = '|', value = {
                "CT-EU-01 = CT-DC-01 | | ''",
                "CT-EU-02 = CT-DC-02 | 2026-12-01 | 01/12/2026",
                "CT-EU-03 | +10000-01-01 | 01/01/+10000"})
        void conversorToStringEachUse(String id, String fecha, String esperado) throws Exception {
            String texto = enHiloFx(() -> desde().getConverter().toString(fecha == null ? null : LocalDate.parse(fecha)));

            assertEquals(esperado, texto, id);
        }
    }

    @Nested
    @DisplayName("VF · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("VF-PW-01 a VF-PW-20 (each use: 01, 02, 03, 05, 07, 09, 11, 13, 15, 17 y 19)")
        @CsvSource(delimiter = '|', value = {
                "VF-PW-01 = VF-DC-02 = VF-MC-01 | W1 Q1 | 2026-12-01", "VF-PW-02 | W1 Q2 | 2026-12-01",
                "VF-PW-03 = VF-DC-01 = VF-MC-02 | W2 Q1 | 2026-12-01", "VF-PW-04 | W2 Q2 | 2026-12-01",
                "VF-PW-05 | W3 Q1 | ", "VF-PW-06 | W3 Q2 | ",
                "VF-PW-07 | W4 Q1 | ", "VF-PW-08 | W4 Q2 | ",
                "VF-PW-09 | W5 Q1 | ", "VF-PW-10 | W5 Q2 | ",
                "VF-PW-11 | W6 Q1 | ", "VF-PW-12 | W6 Q2 | ",
                "VF-PW-13 | W7 Q1 | 2028-02-29", "VF-PW-14 | W7 Q2 | 2028-02-29",
                "VF-PW-15 | W8 Q1 | 2027-04-30", "VF-PW-16 | W8 Q2 | 2027-04-30",
                "VF-PW-17 | W9 Q1 | ", "VF-PW-18 | W9 Q2 | ",
                "VF-PW-19 | W10 Q1 | ", "VF-PW-20 | W10 Q2 | "})
        void fechasPairwise(String id, String entradas, String esperado) throws Exception {
            String[] codigos = entradas.trim().split(" ");
            boolean esDesde = codigos[1].equals("Q1");
            LocalDate leida = enHiloFx(() -> {
                DatePicker campo = esDesde ? desde() : (DatePicker) ventana.lookup("#campoHasta");
                if (codigos[0].equals("W1")) {
                    campo.setValue(LocalDate.of(2026, 12, 1));
                } else {
                    campo.getEditor().setText(FECHAS[Integer.parseInt(codigos[0].substring(1)) - 1]);
                }
                return esDesde ? ventana.obtenerDesde() : ventana.obtenerHasta();
            });

            assertEquals(esperado == null ? null : LocalDate.parse(esperado), leida, id);
        }
    }

    private DatePicker desde() {
        return (DatePicker) ventana.lookup("#campoDesde");
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> estado() {
        return (ComboBox<String>) ventana.lookup("#campoEstado");
    }

    private TableView<?> tabla(String id) {
        return (TableView<?>) ventana.lookup(id);
    }

    /** Muestra la lista y devuelve el texto de cada columna de la fila indicada. */
    private List<Object> fila(String idTabla, Runnable mostrar, int indice) throws Exception {
        return enHiloFx(() -> {
            mostrar.run();
            return tabla(idTabla).getColumns().stream().<Object>map(columna -> columna.getCellData(indice)).toList();
        });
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
