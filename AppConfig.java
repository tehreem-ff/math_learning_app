package com.mathapp.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;


public class AppConfig {

    private static final Logger     LOGGER = Logger.getLogger(AppConfig.class.getName());
    private static final Properties PROPS  = new Properties();
    private static final String     PATH   = "/com/mathapp/config/config.properties";

    static {
        try (InputStream in = AppConfig.class.getResourceAsStream(PATH)) {
            if (in == null) {
                throw new IllegalStateException(
                        "config.properties not found on classpath at: " + PATH);
            }
            PROPS.load(in);
            LOGGER.info("config.properties loaded successfully.");
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to load config.properties", e);
            throw new ExceptionInInitializerError(e);
        }
    }

    private AppConfig() {}

    // database
    public static String getDbUrl()       { return require("db.url");      }
    public static String getDbUsername()  { return require("db.username"); }
    public static String getDbPassword()  { return require("db.password"); }
    public static int    getDbPoolSize()  { return getInt("db.pool.size", 5); }

    // AI API
    public static String getApiKey()      { return require("ai.api.key");  }
    public static String getAiModel()     { return require("ai.model");    }

    // App
    public static int getQuestionsPerSession() {
        return getInt("app.questions.per.session", 10);
    }
    public static int getDefaultDifficulty() {
        return getInt("app.difficulty.default", 1);
    }

    // Helpers

    // returns the value for key, throws if missing or blank
    private static String require(String key) {
        String value = PROPS.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required config key missing or blank: " + key);
        }
        return value.trim();
    }

    // returns an integer property, falling back to defaultValue
    private static int getInt(String key, int defaultValue) {
        String raw = PROPS.getProperty(key);
        if (raw == null || raw.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            LOGGER.warning("Config key '" + key + "' is not a valid int. "
                    + "Using default: " + defaultValue);
            return defaultValue;
        }
    }
}