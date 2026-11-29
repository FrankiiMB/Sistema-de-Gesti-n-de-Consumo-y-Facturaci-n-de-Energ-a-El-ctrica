package altanuevosuministro;

import database.ConexionDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class GeneradorCodigo {

    public static String generarSiguiente(String tabla, String columna, String prefijo, int digitos) {
        int maxCorrelativo = 0;
        String sql = "SELECT " + columna + " FROM " + tabla + " WHERE " + columna + " LIKE ?";

        try (Connection con = ConexionDB.getInstancia().getConexion(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, prefijo + "-%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cod = rs.getString(1);
                    int guion = cod.lastIndexOf('-');
                    if (guion != -1 && guion + 1 < cod.length()) {
                        try {
                            int num = Integer.parseInt(cod.substring(guion + 1));
                            if (num > maxCorrelativo) {
                                maxCorrelativo = num;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error generando código secuencial (" + prefijo + "): " + e.getMessage());
        }

        return String.format("%s-%0" + digitos + "d", prefijo, maxCorrelativo + 1);
    }
}
