package cl.orbitagames.exception;

public class DownstreamUnavailableException extends RuntimeException {

    public DownstreamUnavailableException() {
        super("El servicio no está disponible.");
    }
}
