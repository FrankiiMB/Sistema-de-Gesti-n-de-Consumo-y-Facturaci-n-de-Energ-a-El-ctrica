package dto;

import java.time.LocalDate;

public class OrdenLecturaDTO {

    public String idOrden;
    public String idPeriodo;
    public LocalDate fechaInicioPeriodo;
    public LocalDate fechaFinPeriodo;
    public LocalDate fechaProgramada;
    public String ruta;
    public String bloque;
    public String codigoContratista;
    public String contratista;
    public String estado;

    @Override
    public String toString() {
        return idOrden + " · " + idPeriodo + " (" + ruta + " - " + bloque + ") [" + estado + "]";
    }
}
