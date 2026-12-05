package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteConsultaImagenes;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenConsultada;
import es.uclm.esi.iso2.radiodiagnostico.informe.RespuestaConsultaImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.RespuestaListadoImagenes;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResumenImagen;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConsultarImagen;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU19, unidades KB ({@code buscarImagenes}), KV ({@code verImagen}) y KK (constructor) de
 * {@link ControladorConsultarImagenImpl}. Diseño: docs/testing/CdU19-diseno-pruebas.md.
 * La vista y el cliente HTTP son dobles.
 */
@DisplayName("CdU19 · ControladorConsultarImagenImpl")
class ControladorConsultarImagenImplCdU19Test {

    private static final String MEDICO = "MED-001";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 2, 9, 30);
    private static final List<ResumenImagen> DOS = List.of(
            new ResumenImagen("IMG-002", "INF-002", "Radiografía", FECHA, "torax.png"),
            new ResumenImagen("IMG-001", "INF-001", "TAC", FECHA.minusMonths(2), "craneo.dcm"));
    private static final ImagenConsultada IMAGEN = new ImagenConsultada("IMG-002", "INF-002", "12345678Z",
            "Radiografía", FECHA, "torax.png", new byte[] {1, 2, 3}, "pacs://IMG-002");

    @Nested
    @DisplayName("KB · Pairwise (= producto cartesiano): buscar imágenes")
    class Buscar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KB-PW-01 a KB-PW-20")
        @CsvSource(delimiter = '|', value = {
                "KB-PW-01 = KB-DC-03 = KB-MC-03 | D1 C1 | LISTA(2)",
                "KB-PW-02 | D1 C2 | LISTA(0)",
                "KB-PW-03 = KB-DC-04 | D1 C3 | ERROR(servidor)",
                "KB-PW-04 | D1 C4 | ERROR(conexión)",
                "KB-PW-05 (PF-4) | D1 C5 | ERROR(conexión)",
                "KB-PW-06 = KB-DC-01 | D2 C1 | ERROR(dni)",
                "KB-PW-07 | D2 C2 | ERROR(dni)",
                "KB-PW-08 | D2 C3 | ERROR(dni)",
                "KB-PW-09 | D2 C4 | ERROR(dni)",
                "KB-PW-10 | D2 C5 | ERROR(dni)",
                "KB-PW-11 = KB-MC-02 | D3 C1 | ERROR(dni)",
                "KB-PW-12 | D3 C2 | ERROR(dni)",
                "KB-PW-13 | D3 C3 | ERROR(dni)",
                "KB-PW-14 | D3 C4 | ERROR(dni)",
                "KB-PW-15 | D3 C5 | ERROR(dni)",
                "KB-PW-16 = KB-MC-01 | D4 C1 | ERROR(dni)",
                "KB-PW-17 | D4 C2 | ERROR(dni)",
                "KB-PW-18 | D4 C3 | ERROR(dni)",
                "KB-PW-19 | D4 C4 | ERROR(dni)",
                "KB-PW-20 | D4 C5 | ERROR(dni)"})
        void buscar(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            VistaFalsa vista = new VistaFalsa();
            vista.dni = switch (e[0]) {
                case "D1" -> "12345678Z";
                case "D2" -> "";
                case "D3" -> " ";
                case "D4" -> null;
                default -> throw new IllegalArgumentException(e[0]);
            };
            ClienteFalso cliente = new ClienteFalso(e[1]);

            new ControladorConsultarImagenImpl(vista, cliente, MEDICO).buscarImagenes();

            switch (esperado) {
                case "LISTA(2)" -> {
                    assertEquals(DOS, vista.imagenesMostradas, id);
                    assertEquals("2 imagen(es) encontradas.", vista.mensajeListado, id);
                    assertNull(vista.error, id);
                }
                case "LISTA(0)" -> {
                    assertEquals(List.of(), vista.imagenesMostradas, id);
                    assertEquals("El paciente 12345678Z no tiene imágenes disponibles.", vista.mensajeListado, id);
                    assertNull(vista.error, id);
                }
                case "ERROR(servidor)" -> comprobarError(vista, "El campo paciente es obligatorio.", id);
                case "ERROR(conexión)" -> comprobarError(vista, ControladorConsultarImagenImpl.MENSAJE_SIN_CONEXION, id);
                case "ERROR(dni)" -> {
                    comprobarError(vista, ControladorConsultarImagenImpl.MENSAJE_SIN_DNI, id);
                    assertEquals(0, cliente.llamadas, id + ": no se llama al servidor");
                }
                default -> fail(esperado);
            }
            if (!esperado.equals("ERROR(dni)")) {
                assertEquals(1, cliente.llamadas, id);
                assertEquals(MEDICO, cliente.medicoRecibido, id);
                assertEquals("12345678Z", cliente.valorRecibido, id);
            }
        }
    }

    @Nested
    @DisplayName("KV · Pairwise (= producto cartesiano): ver imagen")
    class Ver {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KV-PW-01 a KV-PW-16")
        @CsvSource(delimiter = '|', value = {
                "KV-PW-01 = KV-DC-03 = KV-MC-03 | S1 C1 | IMAGEN",
                "KV-PW-02 = KV-DC-04 | S1 C3 | ERROR(servidor)",
                "KV-PW-03 | S1 C4 | ERROR(conexión)",
                "KV-PW-04 (PF-4) | S1 C5 | ERROR(conexión)",
                "KV-PW-05 = KV-DC-01 = KV-MC-01 | S2 C1 | ERROR(selección)",
                "KV-PW-06 | S2 C3 | ERROR(selección)",
                "KV-PW-07 | S2 C4 | ERROR(selección)",
                "KV-PW-08 | S2 C5 | ERROR(selección)",
                "KV-PW-09 (PF-6) | S3 C1 | ERROR(selección)",
                "KV-PW-10 (PF-6) | S3 C3 | ERROR(selección)",
                "KV-PW-11 (PF-6) | S3 C4 | ERROR(selección)",
                "KV-PW-12 (PF-6) | S3 C5 | ERROR(selección)",
                "KV-PW-13 (PF-6) = KV-MC-02 | S4 C1 | ERROR(selección)",
                "KV-PW-14 (PF-6) | S4 C3 | ERROR(selección)",
                "KV-PW-15 (PF-6) | S4 C4 | ERROR(selección)",
                "KV-PW-16 (PF-6) | S4 C5 | ERROR(selección)"})
        void ver(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            VistaFalsa vista = new VistaFalsa();
            vista.seleccionada = switch (e[0]) {
                case "S1" -> "IMG-002";
                case "S2" -> null;
                case "S3" -> "";
                case "S4" -> " ";
                default -> throw new IllegalArgumentException(e[0]);
            };
            ClienteFalso cliente = new ClienteFalso(e[1]);

            new ControladorConsultarImagenImpl(vista, cliente, MEDICO).verImagen();

            switch (esperado) {
                case "IMAGEN" -> {
                    assertEquals(IMAGEN, vista.imagenMostrada, id);
                    assertNull(vista.error, id);
                }
                case "ERROR(servidor)" -> comprobarError(vista,
                        "La imagen IMG-002 no pertenece a un paciente de este médico.", id);
                case "ERROR(conexión)" -> comprobarError(vista, ControladorConsultarImagenImpl.MENSAJE_SIN_CONEXION, id);
                case "ERROR(selección)" -> {
                    comprobarError(vista, ControladorConsultarImagenImpl.MENSAJE_SIN_SELECCION, id);
                    assertEquals(0, cliente.llamadas, id + ": no se llama al servidor");
                }
                default -> fail(esperado);
            }
            if (!esperado.equals("ERROR(selección)")) {
                assertEquals(1, cliente.llamadas, id);
                assertEquals(MEDICO, cliente.medicoRecibido, id);
                assertEquals("IMG-002", cliente.valorRecibido, id);
            }
        }
    }

    @Nested
    @DisplayName("KK · Pairwise: constructor")
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @DisplayName("KK-PW-01 a KK-PW-04 (matriz ortogonal L4)")
        @CsvSource(delimiter = '|', value = {
                "KK-PW-01 | V V V | OK",
                "KK-PW-02 | V N N | NPE",
                "KK-PW-03 | N V N | NPE",
                "KK-PW-04 | N N V | NPE"})
        void constructor(String id, String entradas, String esperado) {
            String[] e = entradas.split(" ");
            VistaFalsa vista = e[0].equals("V") ? new VistaFalsa() : null;
            ClienteFalso cliente = e[1].equals("V") ? new ClienteFalso("C1") : null;
            String medico = e[2].equals("V") ? MEDICO : null;
            if (esperado.equals("OK")) {
                new ControladorConsultarImagenImpl(vista, cliente, medico).buscarImagenes();
                assertEquals(ControladorConsultarImagenImpl.MENSAJE_SIN_DNI, vista.error, id + ": funciona");
            } else {
                assertThrows(NullPointerException.class,
                        () -> new ControladorConsultarImagenImpl(vista, cliente, medico), id);
            }
        }
    }

    private static void comprobarError(VistaFalsa vista, String mensaje, String id) {
        assertEquals(mensaje, vista.error, id);
        assertNull(vista.imagenesMostradas, id + ": no se muestra ningún listado");
        assertNull(vista.imagenMostrada, id + ": no se muestra ninguna imagen");
    }

    private static final class VistaFalsa implements VistaConsultarImagen {
        String dni;
        String seleccionada;
        List<ResumenImagen> imagenesMostradas;
        String mensajeListado;
        ImagenConsultada imagenMostrada;
        String error;

        @Override
        public String obtenerDniPaciente() {
            return dni;
        }

        @Override
        public String obtenerImagenSeleccionada() {
            return seleccionada;
        }

        @Override
        public void mostrarImagenes(List<ResumenImagen> imagenes, String mensaje) {
            imagenesMostradas = imagenes;
            mensajeListado = mensaje;
        }

        @Override
        public void mostrarImagen(ImagenConsultada imagen) {
            imagenMostrada = imagen;
        }

        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }
    }

    /** C1 correcto (2 imágenes o la imagen), C2 correcto sin imágenes, C3 rechazo, C4 sin conexión, C5 null. */
    private static final class ClienteFalso implements ClienteConsultaImagenes {
        private final String c;
        int llamadas;
        String medicoRecibido;
        String valorRecibido;

        ClienteFalso(String c) {
            this.c = c;
        }

        @Override
        public RespuestaListadoImagenes obtenerImagenesPaciente(String idMedico, String dniPaciente) {
            registrar(idMedico, dniPaciente);
            return switch (c) {
                case "C1" -> new RespuestaListadoImagenes(true, "2 imagen(es) encontradas.", DOS);
                case "C2" -> new RespuestaListadoImagenes(true,
                        "El paciente 12345678Z no tiene imágenes disponibles.", List.of());
                case "C3" -> new RespuestaListadoImagenes(false, "El campo paciente es obligatorio.", List.of());
                default -> null;
            };
        }

        @Override
        public RespuestaConsultaImagen obtenerImagen(String idMedico, String idImagen) {
            registrar(idMedico, idImagen);
            return switch (c) {
                case "C1" -> new RespuestaConsultaImagen(true, "Imagen recuperada.", IMAGEN);
                case "C3" -> new RespuestaConsultaImagen(false,
                        "La imagen IMG-002 no pertenece a un paciente de este médico.", null);
                default -> null;
            };
        }

        private void registrar(String medico, String valor) {
            llamadas++;
            medicoRecibido = medico;
            valorRecibido = valor;
            if (c.equals("C4")) {
                throw new ErrorComunicacionException("Servidor no disponible", new IOException("Conexión rechazada"));
            }
        }
    }
}
