package aplication;

import database.UsuarioDAO.UsuarioDTO;
import java.util.ArrayList;
import java.util.List;

public class ContextoSistema {

    private static UsuarioDTO usuarioActual;

    // Pendiente de migrar al DAO del Proceso 3
    public static final List<String[]> listaMorosidadCortes = new ArrayList<>();

    public static UsuarioDTO getUsuario() {
        return usuarioActual;
    }

    public static void setUsuario(UsuarioDTO usuario) {
        usuarioActual = usuario;
    }

    public static boolean haySesionActiva() {
        return usuarioActual != null;
    }

    public static void cerrarSesion() {
        usuarioActual = null;
    }
}