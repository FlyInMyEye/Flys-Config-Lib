package net.fly.configlib;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper class for regex-based configuration patterns.
 * Useful for text translation and pattern matching in configs.
 */
public class RegexConfigHelper {
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Represents a translation result with capture groups.
     */
    public static class TranslationResult {
        public final String value;
        public final String[] captureGroups;

        public TranslationResult(String value, String[] captureGroups) {
            this.value = value;
            this.captureGroups = captureGroups;
        }

        /**
         * Applies capture groups to a string by replacing $1, $2, etc.
         *
         * @param template The template string
         * @return String with replacements applied
         */
        public String applyToString(String template) {
            if (captureGroups == null || captureGroups.length == 0) {
                return template;
            }

            String result = template;
            for (int i = 0; i < captureGroups.length; i++) {
                if (captureGroups[i] != null) {
                    result = result.replace("$" + (i + 1), captureGroups[i]);
                }
            }
            return result;
        }
    }

    /**
     * Loads pattern mappings from a JsonObject.
     * Supports both exact string matches and regex patterns (prefixed with "regex:").
     *
     * @param config The JsonObject containing mappings
     * @param key The key in the JsonObject to read from
     * @param exactMappings Map to store exact string mappings
     * @param patternMappings Map to store regex pattern mappings
     * @return Number of mappings loaded
     */
    public static int loadPatternMappings(JsonObject config, String key,
                                          Map<String, String> exactMappings,
                                          Map<Pattern, String> patternMappings) {
        if (!config.has(key)) {
            return 0;
        }

        JsonObject mappings = config.getAsJsonObject(key);
        int loadedCount = 0;

        for (Map.Entry<String, JsonElement> entry : mappings.entrySet()) {
            String keyString = entry.getKey();
            String value = entry.getValue().getAsString();

            if (keyString.startsWith("regex:")) {
                String regex = keyString.substring(6);
                try {
                    Pattern pattern = Pattern.compile(regex);
                    patternMappings.put(pattern, value);
                    loadedCount++;
                    LOGGER.debug("Loaded pattern mapping: '{}' -> '{}'", regex, value);
                } catch (Exception e) {
                    LOGGER.error("Invalid regex pattern: {}", regex, e);
                }
            } else {
                exactMappings.put(keyString, value);
                loadedCount++;
                LOGGER.debug("Loaded exact mapping: '{}' -> '{}'", keyString, value);
            }
        }

        return loadedCount;
    }

    /**
     * Finds a match for the given text in exact and pattern mappings.
     *
     * @param text The text to match
     * @param exactMappings Map of exact string matches
     * @param patternMappings Map of regex pattern matches
     * @return TranslationResult or null if no match found
     */
    public static TranslationResult findMatch(String text,
                                              Map<String, String> exactMappings,
                                              Map<Pattern, String> patternMappings) {
        // Try exact match first
        if (exactMappings.containsKey(text)) {
            LOGGER.debug("Exact match found for: '{}'", text);
            return new TranslationResult(exactMappings.get(text), null);
        }

        // Try pattern matches
        for (Map.Entry<Pattern, String> entry : patternMappings.entrySet()) {
            Matcher matcher = entry.getKey().matcher(text);
            if (matcher.matches()) {
                String value = entry.getValue();

                String[] captureGroups = null;
                if (matcher.groupCount() > 0) {
                    captureGroups = new String[matcher.groupCount()];
                    for (int i = 0; i < matcher.groupCount(); i++) {
                        captureGroups[i] = matcher.group(i + 1);
                    }
                    LOGGER.debug("Pattern match found for: '{}' with groups: [{}]", text, String.join(", ", captureGroups));
                } else {
                    LOGGER.debug("Pattern match found for: '{}'", text);
                }

                return new TranslationResult(value, captureGroups);
            }
        }

        if (text != null && !text.trim().isEmpty()) {
            LOGGER.trace("No match found for: '{}'", text);
        }
        return null;
    }

    /**
     * Loads a list of strings from a JsonArray.
     *
     * @param config The JsonObject
     * @param key The array key
     * @return Map of loaded strings (value -> value for easy lookup)
     */
    public static Map<String, String> loadStringList(JsonObject config, String key) {
        Map<String, String> result = new HashMap<>();

        if (!config.has(key)) {
            return result;
        }

        JsonArray array = config.getAsJsonArray(key);
        for (JsonElement element : array) {
            if (element.isJsonPrimitive()) {
                String value = element.getAsString();
                result.put(value, value);
            }
        }

        return result;
    }

    /**
     * Validates a regex pattern string.
     *
     * @param regex The regex to validate
     * @return true if valid
     */
    public static boolean isValidRegex(String regex) {
        try {
            Pattern.compile(regex);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Escapes special regex characters in a string for literal matching.
     *
     * @param literal The string to escape
     * @return Escaped string safe for use in regex
     */
    public static String escapeRegex(String literal) {
        return Pattern.quote(literal);
    }
}
