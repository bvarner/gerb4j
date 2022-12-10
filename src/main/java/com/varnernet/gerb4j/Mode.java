package com.varnernet.gerb4j;

public enum Mode {
    MM("millimeter"), IN("inch");

    final String unitName;

    Mode(final String unitName) {
        this.unitName = unitName;
    }

    final String getUnitName() {
        return unitName;
    }
}
