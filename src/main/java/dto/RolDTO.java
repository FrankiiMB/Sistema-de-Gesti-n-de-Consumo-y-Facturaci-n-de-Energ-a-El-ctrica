package dto;

public class RolDTO {

    public int idRol;
    public String categoria;
    public String nombreRol;
    public String prefijo;

    public RolDTO(int idRol, String categoria, String nombreRol, String prefijo) {
        this.idRol = idRol;
        this.categoria = categoria;
        this.nombreRol = nombreRol;
        this.prefijo = prefijo;
    }

    @Override
    public String toString() {
        return categoria + "  ·  " + nombreRol;
    }
}
