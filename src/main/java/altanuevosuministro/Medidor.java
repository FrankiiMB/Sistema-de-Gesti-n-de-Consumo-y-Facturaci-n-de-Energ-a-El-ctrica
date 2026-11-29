package altanuevosuministro;

public class Medidor {

    private String numeroMedidor;
    private String marca;
    private double lecturaInicial;
    private String estado;
    private double factorMedidor;
    private double lecturaAnterior;
    private double lecturaActual;

    public Medidor(String numeroMedidor, String marca, double factorMedidor) {
        this.numeroMedidor = numeroMedidor;
        this.marca = marca;
        this.factorMedidor = factorMedidor > 0 ? factorMedidor : 1.0;
        this.estado = "ACTIVO";
    }

    public void registrarLecturaInicial(double lectura) {
        if (lectura < 0) {
            throw new IllegalArgumentException("La lectura inicial no puede ser negativa.");
        }
        this.lecturaInicial = lectura;
        this.lecturaAnterior = lectura;
        this.lecturaActual = lectura;
    }

    public void actualizarLectura(double valor) {
        if (valor < this.lecturaActual) {
            throw new IllegalArgumentException("La lectura actual no puede ser menor a la anterior.");
        }
        this.lecturaAnterior = this.lecturaActual;
        this.lecturaActual = valor;
    }

    public String getNumeroMedidor() { return numeroMedidor; }
    public String getMarca() { return marca; }
    public double getLecturaInicial() { return lecturaInicial; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public double getFactorMedidor() { return factorMedidor; }
    public void setFactorMedidor(double factorMedidor) { this.factorMedidor = factorMedidor; }
    public double getLecturaAnterior() { return lecturaAnterior; }
    public double getLecturaActual() { return lecturaActual; }
}