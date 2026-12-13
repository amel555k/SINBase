package ba.sinbase.context;

public final class SinBaseContextException extends RuntimeException {
    public SinBaseContextException(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}
