package altanuevosuministro;

public class Trabajador extends Persona {

    private String codigoTrabajador;
    private String cargo;
    private String clave;

    public Trabajador(String codigoTrabajador, String cargo) {
        super();
        this.codigoTrabajador = codigoTrabajador;
        this.cargo = cargo;
    }

    public Trabajador(String codigoTrabajador, String cargo, String nombres, String apellidos, String dni) {
        super(nombres, apellidos, TipoDocumento.DNI, dni, "", "", TipoPersona.NATURAL, "");
        this.codigoTrabajador = codigoTrabajador;
        this.cargo = cargo;
    }

    public Trabajador(String codigoTrabajador, String cargo, String clave,
            String nombres, String apellidos, String dni) {
        super(nombres, apellidos, TipoDocumento.DNI, dni, "", "", TipoPersona.NATURAL, "");
        this.codigoTrabajador = codigoTrabajador;
        this.cargo = cargo;
        this.clave = clave;
    }

    public boolean verificarCredenciales() {
        return codigoTrabajador != null && !codigoTrabajador.isBlank();
    }

    public boolean verificarCredenciales(String usuarioIngresado, String claveIngresada) {
        if (codigoTrabajador == null || clave == null
                || usuarioIngresado == null || claveIngresada == null) {
            return false;
        }
        return codigoTrabajador.equalsIgnoreCase(usuarioIngresado.trim())
                && clave.equals(claveIngresada);
    }

    public String getCodigoTrabajador() {
        return codigoTrabajador;
    }

    public void setCodigoTrabajador(String codigoTrabajador) {
        this.codigoTrabajador = codigoTrabajador;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    @Override
    public String toString() {
        return "Trabajador  ·  " + cargo;
    }
}
