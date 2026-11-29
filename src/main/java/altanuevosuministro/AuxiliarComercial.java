package altanuevosuministro;

import java.util.List;

public class AuxiliarComercial extends Trabajador {

    public AuxiliarComercial(String codigoTrabajador, String cargo) {
        super(codigoTrabajador, cargo);
    }

    public AuxiliarComercial(String codigoTrabajador, String nombres, String apellidos, String dni) {
        super(codigoTrabajador, "Auxiliar Comercial", nombres, apellidos, dni);
    }

    private <T extends IValidable> boolean verificar(T objeto) {
        return objeto != null && objeto.validar();
    }

    public SolicitudSuministro recibirSolicitud(Cliente cliente, Predio predio, List<Documento> documentos) {
        if (cliente == null) {
            return null;
        }
        return cliente.solicitarSuministro(predio, documentos);
    }

    public boolean verificarDocumentacionRequisitos(Expediente expediente, CondicionCliente condicion) {
        return expediente != null && expediente.validar(condicion);
    }

    public boolean verificarDocumentacionRequisitos(Expediente expediente) {
        return verificar(expediente);
    }

    public boolean verificarPredio(Predio predio) {
        return verificar(predio);
    }

    public void firmarContrato(Contrato contrato) {
        if (contrato != null && contrato.validarPotenciaTarifa()) {
            System.out.println("Contrato firmado: " + contrato.getIdContrato());
        }
    }

    public boolean cobrarPresupuesto(double presupuesto) {
        return Double.isFinite(presupuesto) && presupuesto > 0;
    }
}