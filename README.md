# Fly's Config Lib

A shared configuration library for Fly's Minecraft mods providing JSON config management, registry helpers, and NBT pattern matching.

## Features

- **JsonConfigManager**: Generic JSON-based configuration with automatic backup, validation, and hot-reload support
- **RegistryConfigHelper**: Cached registry lookups for items, blocks, and entities
- **NbtPatternMatcher**: Pattern matching for ItemStacks with NBT data (exact and partial matching)
- **RegexConfigHelper**: Regex-based pattern matching for config values and translations

## Usage

### Adding as a Dependency

Add to your `build.gradle`:

```gradle
repositories {
    flatDir {
        dir 'libs'
    }
}

dependencies {
    implementation files('libs/flysconfiglib-1.0.0.jar')
}
```

### JsonConfigManager Example

```java
// Define your config data class
public class MyModConfig {
    public boolean enableFeature = true;
    public int someValue = 42;
}

// Create and initialize the manager
JsonConfigManager<MyModConfig> configManager = new JsonConfigManager<>(
    "mymod.json",
    MyModConfig.class,
    MyModConfig::new,  // Default supplier
    LOGGER
);

configManager.init();

// Access config
MyModConfig config = configManager.get();
if (config.enableFeature) {
    // Do something
}

// Modify and save
configManager.modify(cfg -> {
    cfg.someValue = 100;
});

// Reload
configManager.reload();
```

### RegistryConfigHelper Example

```java
RegistryConfigHelper registry = new RegistryConfigHelper();

// Get items, blocks, entities by string ID
Item diamond = registry.getOrCacheItem("minecraft:diamond");
Block stone = registry.getOrCacheBlock("stone");
EntityType<?> zombie = registry.getOrCacheEntity("minecraft:zombie");

// Clear caches when needed
registry.clearCaches();
```

### NbtPatternMatcher Example

```java
RegistryConfigHelper registry = new RegistryConfigHelper();
NbtPatternMatcher nbtMatcher = new NbtPatternMatcher(registry);

// Parse patterns
// Partial match: "minecraft:potion{Potion:minecraft:healing}"
// Exact match: "=minecraft:potion{Potion:minecraft:healing}"
ParsedPattern pattern = nbtMatcher.parsePattern("minecraft:potion{Potion:minecraft:healing}");

// Test ItemStacks
if (pattern.matches(itemStack)) {
    // Stack matches pattern
}

// Or test multiple patterns at once
if (nbtMatcher.matchesAny(itemStack, "pattern1", "pattern2", "pattern3")) {
    // Matches at least one
}
```

### RegexConfigHelper Example

```java
Map<String, String> exactMappings = new HashMap<>();
Map<Pattern, String> patternMappings = new HashMap<>();

// Load from JSON config
JsonObject config = loadConfigAsJson();
RegexConfigHelper.loadPatternMappings(config, "mappings", exactMappings, patternMappings);

// Find matches
TranslationResult result = RegexConfigHelper.findMatch(
    "Some input text",
    exactMappings,
    patternMappings
);

if (result != null) {
    String translated = result.applyToString("Output with $1 and $2");
}
```

## API Overview

### JsonConfigManager&lt;T&gt;

- `init()` - Initialize config (create default if needed, load from disk)
- `load()` - Load config from disk
- `save()` - Save current config to disk
- `save(T config)` - Save specific config to disk
- `reload()` - Reload config from disk
- `reloadIfChanged()` - Check if file changed and reload
- `get()` - Get current config instance
- `set(T config)` - Update current config instance
- `modify(Consumer<T> transformer)` - Modify and auto-save
- `loadAsJson()` - Load as raw JsonObject for advanced processing

### RegistryConfigHelper

- `getOrCacheItem(String id)` - Get Item by ID with caching
- `getOrCacheBlock(String id)` - Get Block by ID with caching
- `getOrCacheEntity(String id)` - Get EntityType by ID with caching
- `clearCaches()` - Clear all caches
- `static createResourceLocation(String id)` - Create ResourceLocation from string

### NbtPatternMatcher

- `parsePattern(String pattern)` - Parse NBT pattern string
- `matchesAny(ItemStack stack, String... patterns)` - Test if stack matches any pattern
- `clearCache()` - Clear pattern cache
- `ParsedPattern.matches(ItemStack stack)` - Test if stack matches pattern

### RegexConfigHelper

- `static loadPatternMappings(...)` - Load exact and regex mappings from JSON
- `static findMatch(...)` - Find matching value for input text
- `static loadStringList(...)` - Load array of strings from JSON
- `static isValidRegex(String regex)` - Validate regex pattern
- `static escapeRegex(String literal)` - Escape string for literal regex matching
- `TranslationResult.applyToString(String template)` - Apply capture groups to template

## License

MIT License

## Author

Fly
