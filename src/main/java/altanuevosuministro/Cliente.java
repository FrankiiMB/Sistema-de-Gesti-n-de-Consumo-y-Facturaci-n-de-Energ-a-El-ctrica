package altanuevosuministro;

import aplication.GeneradorCodigo;
import lecturafacturacionyrepartoderecibos.Recibo;
import morosidadcorteyreconexion.ConvenioPago;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Cliente extends Persona {

    private String codigoSuministro;
    private CondicionCliente tipoCliente;
    private String estadoServicio;
    private boolean cartaPoderLegalizada;
    private boolean contratoArrendamientoLegalizado;
    private List<Recibo> recibosAsociados = new ArrayList<>();

    public Cliente() {
        super();
    }

    public Cliente(String nombres, String apellidos, TipoDocumento tipoDocumento,
                   String numeroDocumentoIdentidad, String direccion, String telefono,
                   TipoPersona tipoPersona, String correo, CondicionCliente tipoCliente) {
        super(nombres, apellidos, tipoDocumento, numeroDocumentoIdentidad, direccion, telefono, tipoPersona, correo);
        this.tipoCliente = tipoCliente;
        this.estadoServicio = "SIN_SUMINISTRO";
    }

    @Override
    public String mostrarDatos() {
        return super.mostrarDatos() + " - Condición: " + tipoCliente;
    }

    public SolicitudSuministro solicitarSuministro(Predio predio, List<Documento> documentos) {
        String idExpediente = GeneradorCodigo.generarSiguiente("expedientes", "id_expediente", "EXP", 4);
        String idSolicitud = GeneradorCodigo.generarSiguiente("solicitudes_suministro", "id_solicitud", "SOL", 4);

        Expediente exp = new Expediente(idExpediente);
        if (documentos != null) {
            documentos.forEach(exp::agregarDocumento);
        }

        return new SolicitudSuministro(
                idSolicitud,
                this,
                predio,
                EstadoSolicitud.PENDIENTE,
                exp,
                LocalDate.now()
        );
    }

    public void presentarDocumentosCorregidos(Expediente expediente, List<Documento> documentos) {
        if (expediente != null && documentos != null) {
            documentos.forEach(expediente::agregarDocumento);
        }
    }

    public void recibirRecibo(Recibo recibo) {
        if (recibo != null) {
            recibosAsociados.add(recibo);
        }
    }

    public void solicitarNuevaLectura() {
    }

    public double consultarDeuda(Suministro s) {
        return 0;
    }

    public boolean pagarRecibo(Recibo r) {
        return false;
    }

    public ConvenioPago solicitarConvenioPago() {
        return null;
    }

    public boolean solicitarReconexion(Suministro s) {
        return false;
    }

    // Getters y Setters
    public String getCodigoSuministro() {
        return codigoSuministro;
    }

    public void setCodigoSuministro(String codigoSuministro) {
        this.codigoSuministro = codigoSuministro;
    }

    public CondicionCliente getTipoCliente() {
        return tipoCliente;
    }

    public void setTipoCliente(CondicionCliente tipoCliente) {
        this.tipoCliente = tipoCliente;
    }

    public String getEstadoServicio() {
        return estadoServicio;
    }

    public void setEstadoServicio(String estadoServicio) {
        this.estadoServicio = estadoServicio;
    }

    public boolean isCartaPoderLegalizada() {
        return cartaPoderLegalizada;
    }

    public void setCartaPoderLegalizada(boolean cartaPoderLegalizada) {
        this.cartaPoderLegalizada = cartaPoderLegalizada;
    }

    public boolean isContratoArrendamientoLegalizado() {
        return contratoArrendamientoLegalizado;
    }

    public void setContratoArrendamientoLegalizado(boolean contratoArrendamientoLegalizado) {
        this.contratoArrendamientoLegalizado = contratoArrendamientoLegalizado;
    }

    @Override
    public String toString() {
        return "Cliente  ·  Cliente / Titular del suministro";
    }
}