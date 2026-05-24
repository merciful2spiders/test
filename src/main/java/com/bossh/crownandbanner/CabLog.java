package com.bossh.crownandbanner;

import org.slf4j.Logger;

public final class CabLog {
    private CabLog() {
    }

    public static void territory(Logger logger, String message, Object... args) {
        logger.info("[cab:territory] " + message, args);
    }

    public static void faction(Logger logger, String message, Object... args) {
        logger.info("[cab:faction] " + message, args);
    }

    public static void simulation(Logger logger, String message, Object... args) {
        logger.info("[cab:simulation] " + message, args);
    }

    public static void settlement(Logger logger, String message, Object... args) {
        logger.info("[cab:settlement] " + message, args);
    }

    public static void squad(Logger logger, String message, Object... args) {
        logger.info("[cab:squad] " + message, args);
    }

    public static void battle(Logger logger, String message, Object... args) {
        logger.info("[cab:battle] " + message, args);
    }
}
