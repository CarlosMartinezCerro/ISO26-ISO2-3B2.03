package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** CdU32 · Generar informes operativos (RF-23). */
public interface ServicioInformesOperativos {

    /**
     * Genera el informe entre dos fechas, ambas incluidas.
     *
     * @param desde primer día, con formato {@code aaaa-mm-dd}
     * @param hasta último día, con formato {@code aaaa-mm-dd}
     * @throws DatosInformeInvalidosException si falta una fecha, no tiene el formato, {@code desde} es posterior
     *                                        a {@code hasta} o el periodo pasa de {@value ServicioInformesOperativosImpl#DIAS_MAXIMOS} días
     */
    InformeOperativo generar(String desde, String hasta);
}
