package altanuevosuministro;

import java.util.ArrayList;
import java.util.List;

public class Expediente implements IValidable {

    private String idExpediente;
    private boolean completo;
    private List<Documento> documentos = new ArrayList<>();

    public Expediente(String idExpediente) {
        this.idExpediente = idExpediente;
    }

    public void agregarDocumento(Documento doc) {
        if (doc != null) {
            documentos.add(doc);
        }
    }

    private boolean contieneTipoValido(TipoDocumento tipoBuscado) {
        return documentos.stream()
                .anyMatch(d -> d.getTipo() == tipoBuscado && d.validar());
    }

    public boolean validar(CondicionCliente condicion) {
        if (condicion == null) {
            this.completo = false;
            return false;
        }

        List<TipoDocumento> requeridos = new ArrayList<>();
        requeridos.add(TipoDocumento.CARTA_SOLICITUD);
        requeridos.add(TipoDocumento.TITULO_PROPIEDAD);
        requeridos.add(TipoDocumento.CROQUIS);

        if (condicion == CondicionCliente.INQUILINO) {
            requeridos.add(TipoDocumento.CARTA_PODER);
            requeridos.add(TipoDocumento.CONTRATO_ARRENDAMIENTO);
        }

        this.completo = requeridos.stream().allMatch(this::contieneTipoValido);
        return this.completo;
    }

    @Override
    public boolean validar() {
        return validar(CondicionCliente.PROPIETARIO);
    }

    public String getIdExpediente() {
        return idExpediente;
    }

    public boolean isCompleto() {
        return completo;
    }

    public List<Documento> getDocumentos() {
        return new ArrayList<>(documentos);
    }
}
