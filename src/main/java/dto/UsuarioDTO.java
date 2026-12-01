package dto;

public class UsuarioDTO {

    public int idPersona;
    public String codigoUsuario;
    public String clave;
    public int idRol;
    public String nombreRol;
    public String categoriaRol;
    public String nombres;
    public String apellidos;
    public String tipoPersona;
    public String tipoDocumento;
    public String numeroDocumentoIdentidad;
    public String codigoSuministro;
    public String condicionCliente;
    public String direccion;
    public String telefono;
    public String correo;

    // Doble perfil para trabajadores que tambien son clientes
    public boolean tienePerfilTrabajador;
    public boolean tienePerfilCliente;
    public String rolTrabajador;
    public String categoriaTrabajador;
    public String usuarioTrabajador;

    public String getNombreCompleto() {
        return nombres + (apellidos != null && !apellidos.isBlank() ? " " + apellidos : "");
    }

    public void activarModoCliente() {
        this.nombreRol = "Cliente / Titular del suministro";
        this.categoriaRol = "Cliente";
        this.codigoUsuario = (this.codigoSuministro != null && !this.codigoSuministro.isBlank())
                ? this.codigoSuministro
                : this.numeroDocumentoIdentidad;
    }

    public void activarModoTrabajador() {
        this.nombreRol = this.rolTrabajador;
        this.categoriaRol = this.categoriaTrabajador;
        if (this.usuarioTrabajador != null) {
            this.codigoUsuario = this.usuarioTrabajador;
        }
    }
}
