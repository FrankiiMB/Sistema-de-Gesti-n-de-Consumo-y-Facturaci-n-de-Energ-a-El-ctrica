package dto;

public class SuministroActivoDTO {

    public String numeroSuministro;
    public String titular;
    public String direccion;
    public String numeroMedidor;
    public double lecturaAnterior;

    @Override
    public String toString() {
        return numeroSuministro + " - " + titular + " (Med: " + numeroMedidor + ", Ant: " + lecturaAnterior + ")";
    }
}
