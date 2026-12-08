package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Traduce los códigos de los apartados 4.1 a 4.3 de docs/testing/CdU33-diseno-pruebas.md
 * (por ejemplo {@code "A1 C1 D1 R1"}, {@code "N1 S1 R1"} o {@code "N1 D1 S1 E1"}) a valores de prueba.
 * Todos los datos son ficticios (RGPD). Los resultados esperados están escritos a mano a partir del diseño.
 */
final class CasoConfiguracion {

    private static final LocalTime NULA = null;
    private static final String NULO = null;
    private static final Boolean SIN_VALOR = null;

    /** SH. */
    private static final LocalTime[] APERTURA = {LocalTime.of(8, 0), LocalTime.MIDNIGHT, LocalTime.of(8, 15),
            LocalTime.of(8, 0, 30), NULA, LocalTime.of(20, 0), LocalTime.of(23, 30)};
    private static final LocalTime[] CIERRE = {LocalTime.of(20, 0), LocalTime.of(23, 30), LocalTime.of(23, 50),
            LocalTime.of(8, 0), LocalTime.of(7, 30), NULA, LocalTime.of(20, 0, 1), LocalTime.MIDNIGHT};
    private static final Integer[] DURACION = {30, 0, 9, 10, 11, 59, 60, 61, null, 15, 20, 45};

    /** SA. */
    private static final String[] NOMBRE_ALTA = {"Densitometría", " Densitometría ", "a".repeat(99), "a".repeat(100),
            "a".repeat(101), NULO, "", " ", "\u0001", "TAC", "tac", " TAC ", "Ecografia", "a",
            " " + "a".repeat(100) + " ", "A/B"};

    /** SM. */
    private static final String[] NOMBRE_CAMBIO = {"TAC", " tac ", "Densitometría", NULO, "", " ", "Ecografia"};
    /** Nombre con el que está dado de alta el tipo que se debe modificar (null si no existe). */
    private static final String[] NOMBRE_ENCONTRADO = {"TAC", "TAC", NULO, NULO, NULO, NULO, "Ecografía"};

    private static final Boolean[] BOOLEANO = {true, false, SIN_VALOR};

    /** Fragmento que debe contener el mensaje de cada {@code DI(x)} (códigos de los resultados). */
    static final Map<String, String> MENSAJE_DI = Map.ofEntries(
            Map.entry("horaApertura", "El campo horaApertura es obligatorio"),
            Map.entry("horaCierre", "El campo horaCierre es obligatorio"),
            Map.entry("duracionMinutos", "El campo duracionMinutos es obligatorio"),
            Map.entry("duracion", "10, 15, 20, 30 o 60 minutos"),
            Map.entry("minutos", "solo horas y minutos"),
            Map.entry("orden", "anterior a la de cierre"),
            Map.entry("tramos", "tramos de"),
            Map.entry("nombre", "nombre del tipo de prueba es obligatorio"),
            Map.entry("longitud", "más de 100 caracteres"),
            Map.entry("admiteSeguimiento", "El campo admiteSeguimiento es obligatorio"),
            Map.entry("disponible", "El campo disponible es obligatorio"),
            Map.entry("duplicado", "Ya existe"),
            Map.entry("ultimo", "al menos un tipo de prueba disponible"),
            Map.entry("barra", "/"));

    private final Map<Character, Integer> codigos = new HashMap<>();
    final Repositorio repositorio = new Repositorio();
    final ServicioConfiguracionImpl servicio = new ServicioConfiguracionImpl(repositorio);
    /** Catálogo antes de llamar al servicio. */
    final List<TipoPrueba> catalogoInicial;

    CasoConfiguracion(String texto) {
        for (String codigo : texto.trim().split(" ")) {
            codigos.put(codigo.charAt(0), Integer.parseInt(codigo.substring(1)) - 1);
        }
        if (codigos.containsKey('E') && valor('E') == 1) {
            // E2: solo TAC disponible.
            TipoPrueba.POR_DEFECTO.stream().filter(tipo -> !tipo.nombre().equals("TAC"))
                    .forEach(tipo -> repositorio.guardarTipoPrueba(
                            new TipoPrueba(tipo.nombre(), tipo.admiteSeguimiento(), false)));
        }
        catalogoInicial = repositorio.buscarTiposPrueba();
        if (codigos.containsKey('E')) {
            repositorio.falloLeerTipos = valor('E') == 2;
            repositorio.falloGuardarTipo = valor('E') == 3;
        } else if (codigos.containsKey('N')) {
            repositorio.falloLeerTipos = valor('R') == 1;
            repositorio.falloGuardarTipo = valor('R') == 2;
        } else if (codigos.containsKey('R')) {
            repositorio.falloGuardarHorario = valor('R') == 1;
        }
    }

    LocalTime apertura() {
        return APERTURA[valor('A')];
    }

    LocalTime cierre() {
        return CIERRE[valor('C')];
    }

    Integer duracion() {
        return DURACION[valor('D')];
    }

    String nombreAlta() {
        return NOMBRE_ALTA[valor('N')];
    }

    String nombreCambio() {
        return NOMBRE_CAMBIO[valor('N')];
    }

    String nombreEncontrado() {
        return NOMBRE_ENCONTRADO[valor('N')];
    }

    Boolean seguimiento() {
        return BOOLEANO[valor('S')];
    }

    Boolean disponible() {
        return BOOLEANO[valor('D')];
    }

    private int valor(char variable) {
        return codigos.get(variable);
    }

    /** Repositorio en memoria que puede fallar en cada operación. */
    static final class Repositorio extends ParametrosRepositorioEnMemoria {
        boolean falloLeerHorario;
        boolean falloGuardarHorario;
        boolean falloBorrarHorario;
        boolean falloLeerTipos;
        boolean falloGuardarTipo;

        @Override
        public synchronized Optional<HorarioCitacion> buscarHorario() {
            fallar(falloLeerHorario);
            return super.buscarHorario();
        }

        @Override
        public synchronized void guardarHorario(HorarioCitacion nuevo) {
            fallar(falloGuardarHorario);
            super.guardarHorario(nuevo);
        }

        @Override
        public synchronized void borrarHorario() {
            fallar(falloBorrarHorario);
            super.borrarHorario();
        }

        @Override
        public synchronized List<TipoPrueba> buscarTiposPrueba() {
            fallar(falloLeerTipos);
            return super.buscarTiposPrueba();
        }

        @Override
        public synchronized void guardarTipoPrueba(TipoPrueba tipo) {
            fallar(falloGuardarTipo);
            super.guardarTipoPrueba(tipo);
        }

        /** Lo que hay guardado, sin provocar fallos. */
        synchronized Optional<HorarioCitacion> horarioGuardado() {
            return super.buscarHorario();
        }

        synchronized List<TipoPrueba> catalogoGuardado() {
            return super.buscarTiposPrueba();
        }

        private static void fallar(boolean fallo) {
            if (fallo) {
                throw new IllegalStateException("detalle interno");
            }
        }
    }
}
