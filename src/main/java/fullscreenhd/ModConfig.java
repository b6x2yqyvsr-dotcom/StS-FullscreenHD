package fullscreenhd;

import com.evacipated.cardcrawl.modthespire.lib.SpireConfig;
import java.io.IOException;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Persistent settings for Fullscreen HD. */
public final class ModConfig {
    public static final String MOD_ID = "fullscreenhd";
    private static final String CONFIG_NAME = "FullscreenHD";
    private static final String KEY_FORCE_FULLSCREEN = "forceFullscreen";
    private static final String KEY_HD_CHARACTER_SELECT = "hdCharacterSelect";
    private static final Logger logger = LogManager.getLogger(FullscreenHD.class.getName());

    private static SpireConfig config;
    private static boolean loaded = false;
    private static boolean forceFullscreen = true;
    private static boolean hdCharacterSelect = true;

    private ModConfig() {
    }

    /**
     * Loads the MTS config. Safe to call more than once.
     * Defaults are deliberately aggressive: the whole point of the mod is to
     * start the game at native fullscreen resolution instead of the game's
     * upscaled 1440x900 (or otherwise scaled) fallback.
     */
    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Properties defaults = new Properties();
        defaults.setProperty(KEY_FORCE_FULLSCREEN, Boolean.TRUE.toString());
        defaults.setProperty(KEY_HD_CHARACTER_SELECT, Boolean.TRUE.toString());
        try {
            config = new SpireConfig(MOD_ID, CONFIG_NAME, defaults);
            forceFullscreen = config.getBool(KEY_FORCE_FULLSCREEN);
            hdCharacterSelect = config.getBool(KEY_HD_CHARACTER_SELECT);
            // Materialize the default keys so the properties file is easy to
            // inspect/edit even before the user touches the in-game panel.
            boolean changed = false;
            if (!config.has(KEY_FORCE_FULLSCREEN)) {
                config.setBool(KEY_FORCE_FULLSCREEN, forceFullscreen);
                changed = true;
            }
            if (!config.has(KEY_HD_CHARACTER_SELECT)) {
                config.setBool(KEY_HD_CHARACTER_SELECT, hdCharacterSelect);
                changed = true;
            }
            if (changed) {
                config.save();
            }
            logger.info("[FullscreenHD] Config loaded: forceFullscreen={}, hdCharacterSelect={}",
                    forceFullscreen, hdCharacterSelect);
        } catch (Exception e) {
            // Never let a config IO problem stop the game from starting.
            forceFullscreen = true;
            hdCharacterSelect = true;
            logger.warn("[FullscreenHD] Could not load config, using defaults: {}", e.toString());
        }
    }

    public static boolean isForceFullscreen() {
        if (!loaded) {
            load();
        }
        return forceFullscreen;
    }

    public static boolean isHdCharacterSelect() {
        if (!loaded) {
            load();
        }
        return hdCharacterSelect;
    }

    public static void setForceFullscreen(boolean value) {
        if (!loaded) {
            load();
        }
        forceFullscreen = value;
        save();
        logger.info("[FullscreenHD] Config saved: forceFullscreen={}", value);
    }

    public static void setHdCharacterSelect(boolean value) {
        if (!loaded) {
            load();
        }
        hdCharacterSelect = value;
        save();
        logger.info("[FullscreenHD] Config saved: hdCharacterSelect={}", value);
    }

    private static void save() {
        if (config == null) {
            return;
        }
        try {
            config.setBool(KEY_FORCE_FULLSCREEN, forceFullscreen);
            config.setBool(KEY_HD_CHARACTER_SELECT, hdCharacterSelect);
            config.save();
        } catch (IOException e) {
            logger.warn("[FullscreenHD] Could not save config: {}", e.toString());
        }
    }
}
