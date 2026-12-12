package co.portafolio.citas.exception;

public class ConflictoException extends ReglaNegocioException {

    public ConflictoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
