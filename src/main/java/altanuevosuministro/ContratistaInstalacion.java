package altanuevosuministro;

import aplication.GeneradorCodigo;
import java.time.LocalDate;

public class ContratistaInstalacion extends Trabajador {

    private String empresaContratista;

    public ContratistaInstalacion(String empresaContratista) {
        super("K-0001", "Contratista de instalación");
        this.empresaContratista = empresaContratista;
    }

    public ContratistaInstalacion(String codigo, String empresaContratista, String ruc) {
        super(codigo, "Contratista de instalación", empresaContratista, "", ruc);
        this.empresaContratista = empresaContratista;
    }

    public ActaInstalacion ejecutarInstalacionAcometidaMedidor(OrdenInstalacion orden) {
        if (orden != null) {
            orden.setEstadoInstalacion(EstadoInstalacion.EJECUTADA);
        }

        String numMedidor = GeneradorCodigo.generarSiguiente(
                "actas_instalacion", "numero_medidor_instalado", "MED", 6);
        String idActa = GeneradorCodigo.generarSiguiente(
                "actas_instalacion", "id_acta", "ACT", 4);

        ActaInstalacion acta = new ActaInstalacion(
                idActa,
                numMedidor,
                LocalDate.now(),
                true,
                "Instalación de acometida y medidor ejecutada."
        );

        acta.emitirActa();
        return acta;
    }

    public void enviarActaConformidad(ActaInstalacion acta) {
        if (acta != null) {
            acta.emitirActa();
        }
    }

    public String getEmpresaContratista() {
        return empresaContratista;
    }

    @Override
    public String toString() {
        return "Contratista  ·  Contratista de instalación";
    }
}
