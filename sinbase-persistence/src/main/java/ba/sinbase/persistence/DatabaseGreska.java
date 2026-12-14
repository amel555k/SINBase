package ba.sinbase.persistence;

public final class DatabaseGreska extends RuntimeException {
    public DatabaseGreska(String poruka, Throwable uzrok) {
        super(poruka, uzrok);
    }
}
