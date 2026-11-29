package altanuevosuministro;

import morosidadcorteyreconexion.OrdenCorte;
import morosidadcorteyreconexion.OrdenReconexion;

public class SupervisorControlComercial extends Trabajador {

    public SupervisorControlComercial() {
        super("T-0002", "Supervisor de Control Comercial");
    }

    public SupervisorControlComercial(String codigoTrabajador, String nombres, String apellidos, String dni) {
        super(codigoTrabajador, "Supervisor de Control Comercial", nombres, apellidos, dni);
    }

    public boolean evaluarFactibilidadTecnica(Predio predio) {
        return predio != null && predio.isEsFactible();
    }

    public boolean registrarResultadoFactibilidad(SolicitudSuministro solicitud, int esViable) {
        if (solicitud == null || solicitud.getPredio() == null) {
            return false;
        }

        boolean viable = (esViable == 1);
        solicitud.getPredio().setEsFactible(viable);
        solicitud.actualizarEstado(viable ? EstadoSolicitud.APROBADA : EstadoSolicitud.RECHAZADA);

        return viable;
    }

    public void coordinarInstalacion(OrdenInstalacion orden) {
        if (orden != null) {
            orden.generarOrden();
        }
    }

    public void coordinarYSupervisarCorte(OrdenCorte orden) {
    }

    public void coordinarYSupervisarReconexion(OrdenReconexion orden) {
    }
}
