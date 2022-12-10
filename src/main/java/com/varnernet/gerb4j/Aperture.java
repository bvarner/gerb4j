package com.varnernet.gerb4j;

public abstract class Aperture {
    private final String id;

    protected Aperture(final String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
