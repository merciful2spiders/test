package com.bossh.crownandbanner.squad;

public enum SquadFormation {
    LINE,
    COLUMN,
    DEFENSIVE_RING;

    public double[] offset(int index, int total) {
        return switch (this) {
            case LINE -> new double[]{(index - total / 2.0) * 1.5, 0, -2};
            case COLUMN -> new double[]{0, 0, -index * 2.0 - 2};
            case DEFENSIVE_RING -> {
                double angle = (Math.PI * 2 * index) / Math.max(1, total);
                yield new double[]{Math.cos(angle) * 2.5, 0, Math.sin(angle) * 2.5};
            }
        };
    }
}
