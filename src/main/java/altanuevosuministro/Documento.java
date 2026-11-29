package altanuevosuministro;

public class Documento implements IValidable {

    private TipoDocumento tipo;
    private String estadoValidacion;
    private String rutaArchivo;

    public Documento(TipoDocumento tipo, String estadoValidacion, String rutaArchivo) {
        this.tipo = tipo;
        this.estadoValidacion = estadoValidacion;
        this.rutaArchivo = rutaArchivo;
    }

    @Override
    public boolean validar() {
        return tipo != null
                && rutaArchivo != null
                && !rutaArchivo.isBlank()
                && ("VALIDADO".equalsIgnoreCase(estadoValidacion)
                || "PRESENTADO".equalsIgnoreCase(estadoValidacion));
    }

    public void marcarComoObservado() {
        this.estadoValidacion = "OBSERVADO";
    }

    public TipoDocumento getTipo() {
        return tipo;
    }

    public String getEstadoValidacion() {
        return estadoValidacion;
    }

    public void setEstadoValidacion(String estadoValidacion) {
        this.estadoValidacion = estadoValidacion;
    }

    public String getRutaArchivo() {
        return rutaArchivo;
    }
}