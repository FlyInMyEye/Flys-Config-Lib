package net.fly.configlib;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper class for NBT pattern matching on ItemStacks.
 * Supports both exact and partial NBT matching.
 */
public class NbtPatternMatcher {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern NBT_PATTERN = Pattern.compile("^([a-z0-9_.-]+:[a-z0-9_./-]+)\\{(.+)\\}$");

    private final Map<String, ParsedPattern> patternCache = new ConcurrentHashMap<>();
    private final RegistryConfigHelper registryHelper;

    public NbtPatternMatcher(RegistryConfigHelper registryHelper) {
        this.registryHelper = registryHelper;
    }

    /**
     * Represents a parsed NBT pattern.
     */
    public static class ParsedPattern {
        private final Item item;
        private final CompoundTag nbtPattern;
        private final String originalString;
        private final boolean exactMatch;

        public ParsedPattern(Item item, CompoundTag nbtPattern, String originalString, boolean exactMatch) {
            this.item = item;
            this.nbtPattern = nbtPattern;
            this.originalString = originalString;
            this.exactMatch = exactMatch;
        }

        /**
         * Tests if an ItemStack matches this pattern.
         *
         * @param stack The ItemStack to test
         * @return true if the stack matches
         */
        public boolean matches(ItemStack stack) {
            if (stack.isEmpty() || stack.getItem() != item) {
                return false;
            }

            if (nbtPattern == null || nbtPattern.isEmpty()) {
                return true;
            }

            CompoundTag stackNbt = stack.getTag();
            if (stackNbt == null) {
                return false;
            }

            if (exactMatch) {
                return nbtPattern.equals(stackNbt);
            } else {
                return nbtContains(stackNbt, nbtPattern);
            }
        }

        /**
         * Recursively checks if stackNbt contains all keys/values from pattern.
         */
        private boolean nbtContains(CompoundTag stackNbt, CompoundTag pattern) {
            for (String key : pattern.getAllKeys()) {
                if (!stackNbt.contains(key)) {
                    return false;
                }

                Tag patternTag = pattern.get(key);
                Tag stackTag = stackNbt.get(key);

                if (patternTag instanceof CompoundTag patternCompound && stackTag instanceof CompoundTag stackCompound) {
                    if (!nbtContains(stackCompound, patternCompound)) {
                        return false;
                    }
                } else if (!Objects.equals(patternTag, stackTag)) {
                    return false;
                }
            }
            return true;
        }

        public Item getItem() {
            return item;
        }

        public String getOriginalString() {
            return originalString;
        }
    }

    /**
     * Parses a pattern string into a ParsedPattern.
     * Format: "modid:itemid{nbt}" or "=modid:itemid{nbt}" for exact match
     *
     * @param pattern The pattern string
     * @return ParsedPattern or null if parsing fails
     */
    public ParsedPattern parsePattern(String pattern) {
        ParsedPattern cached = patternCache.get(pattern);
        if (cached != null) {
            return cached;
        }

        try {
            boolean exactMatch = pattern.startsWith("=");
            if (exactMatch) {
                pattern = pattern.substring(1);
            }

            int braceIndex = pattern.indexOf('{');
            String itemId;
            CompoundTag nbtPattern = null;

            if (braceIndex > 0) {
                itemId = pattern.substring(0, braceIndex).trim();
                String nbtString = pattern.substring(braceIndex).trim();

                try {
                    nbtPattern = TagParser.parseTag(nbtString);
                } catch (Exception e) {
                    LOGGER.error("Failed to parse NBT for pattern '{}': {}", pattern, e.getMessage());
                    return null;
                }
            } else {
                itemId = pattern.trim();
            }

            Item item = registryHelper.getOrCacheItem(itemId);
            if (item == null) {
                LOGGER.warn("Unknown item in NBT pattern: {}", itemId);
                return null;
            }

            ParsedPattern parsed = new ParsedPattern(item, nbtPattern, pattern, exactMatch);
            patternCache.put(pattern, parsed);
            return parsed;

        } catch (Exception e) {
            LOGGER.error("Failed to parse item pattern '{}': {}", pattern, e.getMessage(), e);
            return null;
        }
    }

    /**
     * Parses a simple NBT key pattern (legacy format).
     * Format: "modid:itemid{key1:value1,key2:value2}"
     *
     * @param key The pattern key
     * @return Map of NBT requirements or null if parsing fails
     */
    public Map<String, String> parseSimpleNbtKey(String key) {
        Matcher m = NBT_PATTERN.matcher(key);
        if (!m.matches()) {
            return null;
        }

        String nbtPattern = m.group(2);
        Map<String, String> requirements = new HashMap<>();
        Pattern pairPattern = Pattern.compile("([A-Za-z0-9_]+)\\s*:\\s*\"?([a-z0-9_:.-]+)\"?");
        Matcher pairMatcher = pairPattern.matcher(nbtPattern);

        while (pairMatcher.find()) {
            requirements.put(pairMatcher.group(1), pairMatcher.group(2));
        }

        if (requirements.isEmpty()) {
            LOGGER.warn("Could not parse NBT pattern: {}", nbtPattern);
            return null;
        }

        return requirements;
    }

    /**
     * Tests if an ItemStack matches any of the provided patterns.
     *
     * @param stack The ItemStack to test
     * @param patterns Array of pattern strings
     * @return true if any pattern matches
     */
    public boolean matchesAny(ItemStack stack, String... patterns) {
        for (String pattern : patterns) {
            ParsedPattern parsed = parsePattern(pattern);
            if (parsed != null && parsed.matches(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Clears the pattern cache.
     */
    public void clearCache() {
        patternCache.clear();
        LOGGER.debug("Cleared NBT pattern cache");
    }

    /**
     * Gets the size of the pattern cache.
     */
    public int getCacheSize() {
        return patternCache.size();
    }
}
