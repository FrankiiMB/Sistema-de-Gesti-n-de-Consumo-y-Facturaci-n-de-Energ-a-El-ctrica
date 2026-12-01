package dto;

public class EntidadRecaudadoraDTO {

    public String ruc;
    public String nombre;

    @Override
    public String toString() {
        return nombre + " (RUC: " + ruc + ")";
    }
}
