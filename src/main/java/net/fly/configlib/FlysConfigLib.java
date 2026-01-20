package net.fly.configlib;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(FlysConfigLib.MODID)
public class FlysConfigLib {
    public static final String MODID = "flysconfiglib";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FlysConfigLib() {
        LOGGER.info("Fly's Config Lib initialized");
    }
}
