package lecturafacturacionyrepartoderecibos;

public interface CalculableTarifario {

    double calcularConsumoNeto(double lecturaAnterior, double lecturaActual, double factor);

    double calcularCargosFijosYMantenimiento();

    double calcularDescuentoFOSE(double consumoKwh, double cargoTotal);

    double calcularIGV(double subtotal);

}
