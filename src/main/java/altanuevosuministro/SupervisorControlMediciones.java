package altanuevosuministro;

import lecturafacturacionyrepartoderecibos.IncidenciaLectura;
import lecturafacturacionyrepartoderecibos.LecturaMedidor;

public class SupervisorControlMediciones extends Trabajador {

    public SupervisorControlMediciones() {
        super("T-0003", "Supervisor de Control de Mediciones");
    }

    public SupervisorControlMediciones(String codigoTrabajador, String nombres, String apellidos, String dni) {
        super(codigoTrabajador, "Supervisor de Control de Mediciones", nombres, apellidos, dni);
    }

    public OrdenInstalacion programarInstalacion(SolicitudSuministro solicitud, ContratistaInstalacion contratista) {
        if (solicitud == null || contratista == null) {
            return null;
        }
        OrdenInstalacion orden = new OrdenInstalacion(solicitud, contratista);
        orden.generarOrden();
        return orden;
    }

    // Responsabilidades del mismo rol en el módulo de Lectura y Facturación (UML)
    public void observarLecturaYSolicitarCorreccion(LecturaMedidor lectura) {
        if (lectura != null && !lectura.validar()) {
            System.out.println("Lectura observada para corrección: " + lectura.getIdLectura());
        }
    }

    public void gestionarIncidenciaLectura(IncidenciaLectura incidencia) {
        // Gestionado en la vista/DAO de Lectura y Facturación
    }

    public boolean autorizarCalculoEspecial(Medidor medidor) {
        return medidor != null && "ACTIVO".equalsIgnoreCase(medidor.getEstado());
    }
}