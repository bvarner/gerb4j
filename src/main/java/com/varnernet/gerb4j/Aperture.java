package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

public abstract class Aperture {
    private final String id;

    private Point2D.Double origin;

    protected Aperture(final String id) {
        this.id = id;
        this.origin = new Point2D.Double();
    }

    public String getId() {
        return id;
    }

    public Point2D.Double getOrigin() {
        return (Point2D.Double) this.origin.clone();
    }

    public void setOrigin(final Point2D.Double origin) {
        this.origin.setLocation(origin);
    }

}
