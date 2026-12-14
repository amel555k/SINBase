package ba.sinbase.core.domain;

public record UlazPromjeneVlasnistva(
        boolean potvrdaOVlasnistvu,
        boolean registarskeTablice,
        Novac iznosPolise) {
}
