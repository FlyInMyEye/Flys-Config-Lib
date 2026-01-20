package net.fly.configlib;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Generic JSON-based configuration manager.
 * Handles loading, saving, validation, and error recovery for mod configurations.
 *
 * @param <T> The type of the configuration data class
 */
public class JsonConfigManager<T> {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private final Logger logger;
    private final Path configFile;
    private final Class<T> configClass;
    private final Supplier<T> defaultSupplier;
    private T currentConfig;
    private long lastModified = 0;

    /**
     * Creates a new JSON config manager.
     *
     * @param configFileName Name of the config file (e.g., "mymod.json")
     * @param configClass Class of the config data type
     * @param defaultSupplier Supplier that creates a default config instance
     * @param logger Logger instance for this config
     */
    public JsonConfigManager(String configFileName, Class<T> configClass, Supplier<T> defaultSupplier, Logger logger) {
        this.configFile = FMLPaths.CONFIGDIR.get().resolve(configFileName);
        this.configClass = configClass;
        this.defaultSupplier = defaultSupplier;
        this.logger = logger != null ? logger : LogUtils.getLogger();
    }

    /**
     * Initializes the config, creating default if needed and loading from disk.
     */
    public void init() {
        try {
            if (!Files.exists(configFile.getParent())) {
                Files.createDirectories(configFile.getParent());
            }

            if (!Files.exists(configFile)) {
                logger.info("Config file not found, creating default: {}", configFile.getFileName());
                createDefault();
            }

            load();
        } catch (Exception e) {
            logger.error("Failed to initialize config, using defaults", e);
            currentConfig = defaultSupplier.get();
        }
    }

    /**
     * Creates and saves a default configuration file.
     */
    public void createDefault() {
        try {
            T defaultConfig = defaultSupplier.get();
            try (FileWriter writer = new FileWriter(configFile.toFile())) {
                GSON.toJson(defaultConfig, writer);
            }
            currentConfig = defaultConfig;
            logger.info("Created default config at: {}", configFile.getFileName());
        } catch (IOException e) {
            logger.error("Failed to create default config", e);
        }
    }

    /**
     * Loads configuration from disk.
     * If loading fails, backs up the corrupted file and uses defaults.
     */
    public void load() {
        try {
            if (!Files.exists(configFile)) {
                logger.warn("Config file does not exist: {}", configFile);
                currentConfig = defaultSupplier.get();
                return;
            }

            try (FileReader reader = new FileReader(configFile.toFile())) {
                T loaded = GSON.fromJson(reader, configClass);
                if (loaded != null) {
                    currentConfig = loaded;
                    lastModified = Files.getLastModifiedTime(configFile).toMillis();
                    logger.info("Loaded config from: {}", configFile.getFileName());
                } else {
                    logger.warn("Config file contains null data, using defaults");
                    currentConfig = defaultSupplier.get();
                }
            }
        } catch (JsonSyntaxException e) {
            logger.error("JSON syntax error in config file: {}", e.getMessage());
            backupCorruptedConfig();
            currentConfig = defaultSupplier.get();
        } catch (IOException e) {
            logger.error("Failed to load config", e);
            currentConfig = defaultSupplier.get();
        }
    }

    /**
     * Saves the current configuration to disk.
     */
    public void save() {
        try {
            try (FileWriter writer = new FileWriter(configFile.toFile())) {
                GSON.toJson(currentConfig, writer);
            }
            lastModified = Files.getLastModifiedTime(configFile).toMillis();
            logger.info("Saved config to: {}", configFile.getFileName());
        } catch (IOException e) {
            logger.error("Failed to save config", e);
        }
    }

    /**
     * Saves a specific configuration object to disk.
     *
     * @param config The configuration to save
     */
    public void save(T config) {
        this.currentConfig = config;
        save();
    }

    /**
     * Reloads the configuration from disk.
     */
    public void reload() {
        logger.info("Reloading config: {}", configFile.getFileName());
        load();
    }

    /**
     * Checks if the config file has been modified externally and reloads if needed.
     *
     * @return true if the config was reloaded
     */
    public boolean reloadIfChanged() {
        try {
            if (!Files.exists(configFile)) {
                return false;
            }

            long currentModified = Files.getLastModifiedTime(configFile).toMillis();
            if (currentModified > lastModified) {
                reload();
                return true;
            }
        } catch (IOException e) {
            logger.error("Failed to check config file modification time", e);
        }
        return false;
    }

    /**
     * Gets the current configuration.
     *
     * @return The current config instance
     */
    public T get() {
        return currentConfig;
    }

    /**
     * Updates the current configuration.
     *
     * @param config The new config instance
     */
    public void set(T config) {
        this.currentConfig = config;
    }

    /**
     * Loads configuration as a raw JsonObject for advanced processing.
     *
     * @return JsonObject or null if loading fails
     */
    public JsonObject loadAsJson() {
        try (FileReader reader = new FileReader(configFile.toFile())) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            logger.error("Failed to load config as JSON", e);
            return null;
        }
    }

    /**
     * Applies a transformation to the current config and saves it.
     *
     * @param transformer Consumer that modifies the config
     */
    public void modify(Consumer<T> transformer) {
        transformer.accept(currentConfig);
        save();
    }

    /**
     * Gets the config file path.
     *
     * @return Path to the config file
     */
    public Path getConfigPath() {
        return configFile;
    }

    /**
     * Backs up a corrupted config file with a timestamp.
     */
    private void backupCorruptedConfig() {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path backupPath = configFile.getParent().resolve(configFile.getFileName() + ".corrupted." + timestamp);
            Files.copy(configFile, backupPath, StandardCopyOption.REPLACE_EXISTING);
            logger.info("Backed up corrupted config to: {}", backupPath.getFileName());
        } catch (IOException e) {
            logger.error("Failed to backup corrupted config", e);
        }
    }
}
