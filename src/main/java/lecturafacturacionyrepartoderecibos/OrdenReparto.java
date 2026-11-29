package lecturafacturacionyrepartoderecibos;

import altanuevosuministro.IValidable;
import aplication.GeneradorCodigo;

public class OrdenReparto implements IValidable {

    private String idReparto;
    private String ruta;
    private ResultadoReparto resultado;
    private boolean requiereCargoFirmado;
    private boolean cargoFirmadoRegistrado;
    private boolean direccionVerificada;

    public OrdenReparto() {
        this.idReparto = GeneradorCodigo.generarSiguiente("ordenes_reparto", "codigo_reparto", "REP", 4);
        this.resultado = resolverResultado("PENDIENTE", "PROGRAMADO");
    }

    public OrdenReparto(String ruta, boolean requiereCargoFirmado) {
        this();
        this.ruta = ruta;
        this.requiereCargoFirmado = requiereCargoFirmado;
    }

    public void registrarEntrega() {
        if (!validar()) {
            throw new IllegalStateException("No se puede registrar una entrega sin ruta válida o sin el cargo firmado requerido.");
        }
        this.resultado = resolverResultado("ENTREGADO", "EXITOSO", "CONFORME");
    }

    public void programarRepartoPosterior(String nuevaDireccion) {
        if (nuevaDireccion != null && !nuevaDireccion.isBlank()) {
            this.direccionVerificada = true;
        }
        this.resultado = resolverResultado("REPROGRAMADO", "FALLIDO", "PENDIENTE");
    }

    public boolean repartirRecibosYRegistrarResultado(OrdenReparto reparto, boolean requiereCargo) {
        if (reparto == null) {
            return false;
        }
        reparto.setRequiereCargoFirmado(requiereCargo);
        if (!reparto.validar()) {
            reparto.programarRepartoPosterior(null);
            return false;
        }
        reparto.registrarEntrega();
        return true;
    }

    @Override
    public boolean validar() {
        boolean rutaValida = ruta != null && !ruta.isBlank();
        boolean cargoValido = !requiereCargoFirmado || cargoFirmadoRegistrado;
        return rutaValida && cargoValido;
    }

    private ResultadoReparto resolverResultado(String... nombres) {
        ResultadoReparto[] valores = ResultadoReparto.values();
        for (String nombre : nombres) {
            for (ResultadoReparto valor : valores) {
                if (valor.name().equalsIgnoreCase(nombre)) {
                    return valor;
                }
            }
        }
        return valores.length > 0 ? valores[0] : null;
    }

    public String getIdReparto() {
        return idReparto;
    }

    public void setIdReparto(String idReparto) {
        this.idReparto = idReparto;
    }

    public String getRuta() {
        return ruta;
    }

    public void setRuta(String ruta) {
        this.ruta = ruta;
    }

    public ResultadoReparto getResultado() {
        return resultado;
    }

    public boolean isRequiereCargoFirmado() {
        return requiereCargoFirmado;
    }

    public void setRequiereCargoFirmado(boolean requiereCargoFirmado) {
        this.requiereCargoFirmado = requiereCargoFirmado;
    }

    public boolean isCargoFirmadoRegistrado() {
        return cargoFirmadoRegistrado;
    }

    public void setCargoFirmadoRegistrado(boolean cargoFirmadoRegistrado) {
        this.cargoFirmadoRegistrado = cargoFirmadoRegistrado;
    }

    public boolean isDireccionVerificada() {
        return direccionVerificada;
    }

    public void setDireccionVerificada(boolean direccionVerificada) {
        this.direccionVerificada = direccionVerificada;
    }
}