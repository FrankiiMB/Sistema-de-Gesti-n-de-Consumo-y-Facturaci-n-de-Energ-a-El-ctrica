package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionDB {

    private static ConexionDB instancia;
    private final String url =
        "jdbc:sqlserver://192.168.18.27:1433;databaseName=EnergiaElectricaDB;encrypt=true;trustServerCertificate=true;"
        + "user=sa; password=404110602;";
    
    private ConexionDB() {
    }

    public static ConexionDB getInstancia() {
        if (instancia == null) {
            instancia = new ConexionDB();
        }
        return instancia;
    }

    public Connection getConexion() throws SQLException {
        return DriverManager.getConnection(url);
    }
}