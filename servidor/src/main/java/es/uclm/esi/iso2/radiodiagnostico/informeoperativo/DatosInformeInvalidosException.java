package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** CdU32 · Las fechas del informe faltan, no tienen el formato aaaa-mm-dd o el periodo no es válido (400). */
public class DatosInformeInvalidosException extends RuntimeException {

    public DatosInformeInvalidosException(String mensaje) {
        super(mensaje);
    }
}
