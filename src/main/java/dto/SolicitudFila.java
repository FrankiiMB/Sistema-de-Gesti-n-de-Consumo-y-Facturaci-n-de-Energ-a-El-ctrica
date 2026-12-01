package dto;

import altanuevosuministro.SolicitudSuministro;

public class SolicitudFila {

    public final SolicitudSuministro solicitud;
    public final int idCliente;
    public final String idContrato;
    public final String idOrdenInstalacion;
    public final String estadoInstalacion;
    public final String idActa;
    public final String numeroMedidorActa;

    public SolicitudFila(SolicitudSuministro solicitud, int idCliente,
            String idContrato, String idOrdenInstalacion,
            String estadoInstalacion, String idActa, String numeroMedidorActa) {
        this.solicitud = solicitud;
        this.idCliente = idCliente;
        this.idContrato = idContrato;
        this.idOrdenInstalacion = idOrdenInstalacion;
        this.estadoInstalacion = estadoInstalacion;
        this.idActa = idActa;
        this.numeroMedidorActa = numeroMedidorActa;
    }
}
