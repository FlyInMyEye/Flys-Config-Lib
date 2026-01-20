package net.fly.configlib;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Helper class for cached registry lookups.
 * Provides methods to resolve items, blocks, and entities from string IDs with caching.
 */
public class RegistryConfigHelper {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final ConcurrentHashMap<String, Item> itemCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Block> blockCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, EntityType<?>> entityCache = new ConcurrentHashMap<>();

    /**
     * Gets or caches an item from a string ID.
     *
     * @param id Item ID (e.g., "minecraft:diamond" or "diamond")
     * @return The Item, or null if not found
     */
    public Item getOrCacheItem(String id) {
        Item cached = itemCache.get(id);
        if (cached != null) {
            return cached;
        }

        try {
            ResourceLocation location = createResourceLocation(id);
            if (location == null) {
                LOGGER.debug("Failed to create ResourceLocation for item: {}", id);
                return null;
            }

            Item item = BuiltInRegistries.ITEM.get(location);
            if (item == null || item == Items.AIR) {
                LOGGER.debug("Item not found in registry: {} (resolved to: {})", id, location);
                return null;
            }

            LOGGER.debug("Successfully resolved item: {} -> {}", id, item);
            itemCache.put(id, item);
            return item;
        } catch (Exception e) {
            LOGGER.debug("Failed to load item: {}", id, e);
            return null;
        }
    }

    /**
     * Gets or caches a block from a string ID.
     *
     * @param id Block ID (e.g., "minecraft:stone" or "stone")
     * @return The Block, or null if not found
     */
    public Block getOrCacheBlock(String id) {
        Block cached = blockCache.get(id);
        if (cached != null) {
            return cached;
        }

        try {
            ResourceLocation location = createResourceLocation(id);
            if (location == null) {
                LOGGER.debug("Failed to create ResourceLocation for block: {}", id);
                return null;
            }

            Block block = BuiltInRegistries.BLOCK.get(location);
            if (block == null || block == Blocks.AIR) {
                LOGGER.debug("Block not found in registry: {} (resolved to: {})", id, location);
                return null;
            }

            LOGGER.debug("Successfully resolved block: {} -> {}", id, block);
            blockCache.put(id, block);
            return block;
        } catch (Exception e) {
            LOGGER.debug("Failed to load block: {}", id, e);
            return null;
        }
    }

    /**
     * Gets or caches an entity type from a string ID.
     *
     * @param id Entity ID (e.g., "minecraft:zombie" or "zombie")
     * @return The EntityType, or null if not found
     */
    public EntityType<?> getOrCacheEntity(String id) {
        EntityType<?> cached = entityCache.get(id);
        if (cached != null) {
            return cached;
        }

        try {
            ResourceLocation location = createResourceLocation(id);
            if (location == null) {
                LOGGER.debug("Failed to create ResourceLocation for entity: {}", id);
                return null;
            }

            EntityType<?> entity = BuiltInRegistries.ENTITY_TYPE.get(location);
            if (entity == null) {
                LOGGER.debug("Entity not found in registry: {} (resolved to: {})", id, location);
                return null;
            }

            LOGGER.debug("Successfully resolved entity: {} -> {}", id, entity);
            entityCache.put(id, entity);
            return entity;
        } catch (Exception e) {
            LOGGER.debug("Failed to load entity: {}", id, e);
            return null;
        }
    }

    /**
     * Creates a ResourceLocation from a string ID.
     * Handles both namespaced (mod:item) and non-namespaced (item) formats.
     *
     * @param id The string ID
     * @return ResourceLocation or null if invalid
     */
    public static ResourceLocation createResourceLocation(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }

        try {
            if (id.contains(":")) {
                int colonIndex = id.indexOf(":");
                String namespace = id.substring(0, colonIndex);
                String path = id.substring(colonIndex + 1);

                if (namespace.isEmpty() || namespace.contains("/")) {
                    LOGGER.debug("Invalid namespace with slash or empty: {}", namespace);
                    return null;
                }

                if (path.isEmpty() || path.startsWith("/") || path.endsWith("/") || path.contains("//")) {
                    LOGGER.debug("Invalid path format: {}", path);
                    return null;
                }

                return new ResourceLocation(namespace, path);
            } else {
                if (id.startsWith("/") || id.endsWith("/") || id.contains("//") || id.contains(":")) {
                    LOGGER.debug("Invalid path format for minecraft namespace: {}", id);
                    return null;
                }

                return new ResourceLocation("minecraft", id);
            }
        } catch (Exception e) {
            LOGGER.debug("Exception creating ResourceLocation for: {}", id, e);
            return null;
        }
    }

    /**
     * Clears all cached entries.
     */
    public void clearCaches() {
        itemCache.clear();
        blockCache.clear();
        entityCache.clear();
        LOGGER.debug("Cleared all registry caches");
    }

    /**
     * Gets the number of cached items.
     */
    public int getItemCacheSize() {
        return itemCache.size();
    }

    /**
     * Gets the number of cached blocks.
     */
    public int getBlockCacheSize() {
        return blockCache.size();
    }

    /**
     * Gets the number of cached entities.
     */
    public int getEntityCacheSize() {
        return entityCache.size();
    }
}
