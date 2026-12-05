package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Traduce los códigos de los apartados 4.1 y 4.2 de docs/testing/CdU30-diseno-pruebas.md
 * (por ejemplo {@code "I1 E1 A3 P1 M1 R1"} o {@code "F1 B1"}) a valores de prueba. Todos los datos son
 * ficticios (RGPD). Los resultados esperados están escritos a mano a partir de las tablas del diseño.
 */
final class CasoGestionPrioridades {

    /** Instante de referencia H: 05/12/2026 a las 10:00. */
    static final LocalDateTime H = LocalDateTime.of(2026, 12, 5, 10, 0);
    static final String ID = "SOL-001";
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime CREADA = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final String NULO = null;
    private static final PrioridadSolicitud[] PRIORIDAD = {PrioridadSolicitud.URGENTE, PrioridadSolicitud.PREFERENTE,
            PrioridadSolicitud.ORDINARIO, null};
    private static final EstadoSolicitud[] ESTADO = {EstadoSolicitud.PENDIENTE, EstadoSolicitud.CITADA,
            EstadoSolicitud.CANCELADA};
    private static final String[] ID_SOLICITUD = {ID, NULO, "", " ", "\u0001", " " + ID + " ", "SOL-999"};
    private static final String[] MOTIVO = {"Empeoramiento clínico", " Empeoramiento clínico ", "a", NULO, "", " ",
            "\u0001", "a".repeat(199), "a".repeat(200), "a".repeat(201), " " + "a".repeat(200) + " "};
    private static final String[] MOTIVO_RECORTADO = {"Empeoramiento clínico", "Empeoramiento clínico", "a", NULO,
            NULO, NULO, NULO, "a".repeat(199), "a".repeat(200), NULO, "a".repeat(200)};

    private final Map<Character, Integer> codigos = new HashMap<>();
    final Clock reloj = Clock.fixed(H.atZone(ZONA).toInstant(), ZONA);
    final Solicitudes solicitudes;
    final Cambios cambios;

    CasoGestionPrioridades(String texto) {
        for (String codigo : texto.trim().split(" ")) {
            codigos.put(codigo.charAt(0), Integer.parseInt(codigo.substring(1)) - 1);
        }
        int r = codigos.getOrDefault('R', 0);
        solicitudes = new Solicitudes(r);
        // R6 (añadido al corregir PX-1): falla el registro y, justo antes, otra operación cita la solicitud.
        cambios = new Cambios(r == 3 || r == 5, r == 5 ? () -> solicitudes.citar(ID) : () -> { });
        if (codigos.containsKey('E')) {
            solicitudes.cargar(guardada());
        }
        if (codigos.containsKey('B')) {
            solicitudes.cargarConsulta(codigos.get('B'));
        }
    }

    String idSolicitud() {
        return ID_SOLICITUD[valor('I')];
    }

    PrioridadSolicitud nuevaPrioridad() {
        return PRIORIDAD[valor('P')];
    }

    String motivo() {
        return MOTIVO[valor('M')];
    }

    PrioridadSolicitud filtro() {
        return valor('F') == 0 ? null : PRIORIDAD[valor('F') - 1];
    }

    /** SOL-001 tal como está guardada antes del caso: estado E y prioridad A. */
    SolicitudPrueba guardada() {
        return new SolicitudPrueba(ID, "FICTICIO-001", "00000001R", "Radiografía", PRIORIDAD[valor('A')],
                ESTADO[valor('E')], CREADA);
    }

    /** SOL-001 tras el cambio (OK, PC1). */
    SolicitudPrueba cambiada() {
        return new SolicitudPrueba(ID, "FICTICIO-001", "00000001R", "Radiografía", nuevaPrioridad(),
                EstadoSolicitud.PENDIENTE, CREADA);
    }

    /** El único cambio que debe quedar registrado (PC1). */
    CambioPrioridad cambio() {
        return new CambioPrioridad(ID, PRIORIDAD[valor('A')], nuevaPrioridad(), MOTIVO_RECORTADO[valor('M')], H);
    }

    private int valor(char variable) {
        return codigos.get(variable);
    }

    /** {@code "[S3, S6]"} → {@code [S3, S6]}; {@code "[]"} → lista vacía. */
    static List<String> ids(String lista) {
        String contenido = lista.trim().substring(1, lista.trim().length() - 1);
        return contenido.isEmpty() ? List.of() : List.of(contenido.split(", "));
    }

    private static SolicitudPrueba solicitud(String id, PrioridadSolicitud prioridad, LocalDateTime fecha,
                                             EstadoSolicitud estado) {
        return new SolicitudPrueba(id, "FICTICIO-00" + id.charAt(1), "00000001R", "Radiografía", prioridad, estado, fecha);
    }

    /**
     * Repositorio de solicitudes. R2: falla al buscar; R3: falla al guardar; R5: otra operación cita la
     * solicitud justo después de que el servicio la lea (devuelve la versión leída, ya desfasada).
     * B3: falla al buscar por estado.
     */
    static final class Solicitudes extends SolicitudRepositorioEnMemoria {
        private final int r;
        private boolean falloConsulta;
        private boolean preparado;
        int consultas;
        /** R5: la otra operación ya ha citado la solicitud (solo si el servicio llegó a buscarla). */
        boolean citadaPorOtraOperacion;

        Solicitudes(int r) {
            this.r = r;
        }

        void cargar(SolicitudPrueba solicitud) {
            super.guardar(solicitud);
            preparado = true;
        }

        /** B1 (tabla del apartado 4.2, desordenada a propósito), B2 vacío o B3 que falla. */
        void cargarConsulta(int b) {
            falloConsulta = b == 2;
            if (b == 0) {
                LocalDateTime dia1 = LocalDateTime.of(2026, 12, 1, 10, 0);
                List.of(solicitud("S9", PrioridadSolicitud.ORDINARIO, null, EstadoSolicitud.PENDIENTE),
                        solicitud("S7", PrioridadSolicitud.URGENTE, LocalDateTime.of(2026, 11, 30, 8, 0),
                                EstadoSolicitud.CITADA),
                        solicitud("S2", PrioridadSolicitud.URGENTE, LocalDateTime.of(2026, 12, 3, 10, 0),
                                EstadoSolicitud.PENDIENTE),
                        solicitud("S5", PrioridadSolicitud.PREFERENTE, LocalDateTime.of(2026, 12, 2, 8, 0),
                                EstadoSolicitud.PENDIENTE),
                        solicitud("S4", PrioridadSolicitud.URGENTE, null, EstadoSolicitud.PENDIENTE),
                        solicitud("S1", PrioridadSolicitud.ORDINARIO, LocalDateTime.of(2026, 12, 1, 9, 0),
                                EstadoSolicitud.PENDIENTE),
                        solicitud("S8", PrioridadSolicitud.ORDINARIO, LocalDateTime.of(2026, 11, 30, 8, 0),
                                EstadoSolicitud.CANCELADA),
                        solicitud("S6", PrioridadSolicitud.URGENTE, dia1, EstadoSolicitud.PENDIENTE),
                        solicitud("S3", PrioridadSolicitud.URGENTE, dia1, EstadoSolicitud.PENDIENTE))
                        .forEach(super::guardar);
            }
            preparado = true;
        }

        /** Otra operación (por ejemplo el CdU25) cita la solicitud tal como esté en ese momento. */
        void citar(String id) {
            super.guardar(super.buscarPorId(id).orElseThrow().conEstado(EstadoSolicitud.CITADA));
            citadaPorOtraOperacion = true;
        }

        /** Lee sin pasar por los fallos simulados, para comprobar las postcondiciones. */
        Optional<SolicitudPrueba> leer(String id) {
            return super.buscarPorId(id);
        }

        @Override
        public Optional<SolicitudPrueba> buscarPorId(String id) {
            if (r == 1) {
                throw new IllegalStateException("No se pudo buscar la solicitud.");
            }
            Optional<SolicitudPrueba> leida = super.buscarPorId(id);
            if (r == 4 && leida.isPresent()) {
                // Otra operación (por ejemplo el CdU25) cita la solicitud entre la lectura y el guardado.
                super.guardar(leida.get().conEstado(EstadoSolicitud.CITADA));
                citadaPorOtraOperacion = true;
            }
            return leida;
        }

        @Override
        public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
            consultas++;
            if (falloConsulta) {
                throw new IllegalStateException("No se pudieron buscar las solicitudes.");
            }
            return super.buscarPorEstado(estado);
        }

        @Override
        public void guardar(SolicitudPrueba solicitud) {
            if (preparado && r == 2) {
                throw new IllegalStateException("No se pudo guardar la solicitud.");
            }
            super.guardar(solicitud);
        }

        /** R3 también falla aquí: desde la corrección de PX-1 el servicio guarda con este método. */
        @Override
        public boolean cambiarPrioridadPendiente(String id, PrioridadSolicitud prioridadEsperada,
                                                 PrioridadSolicitud nuevaPrioridad) {
            if (preparado && r == 2) {
                throw new IllegalStateException("No se pudo guardar la solicitud.");
            }
            return super.cambiarPrioridadPendiente(id, prioridadEsperada, nuevaPrioridad);
        }
    }

    /** Registro de cambios que falla al guardar con R4. */
    static final class Cambios extends CambioPrioridadRepositorioEnMemoria {
        private final boolean falla;

        private final Runnable antesDeFallar;

        Cambios(boolean falla, Runnable antesDeFallar) {
            this.falla = falla;
            this.antesDeFallar = antesDeFallar;
        }

        @Override
        public void guardar(CambioPrioridad cambio) {
            if (falla) {
                antesDeFallar.run();
                throw new IllegalStateException("No se pudo registrar el cambio de prioridad.");
            }
            super.guardar(cambio);
        }
    }
}
