package fullscreenhd.patches;

import com.badlogic.gdx.backends.lwjgl.LwjglApplicationConfiguration;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.megacrit.cardcrawl.core.DisplayConfig;
import com.megacrit.cardcrawl.desktop.DesktopLauncher;
import fullscreenhd.DisplayModes;
import fullscreenhd.FullscreenHD;
import fullscreenhd.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs inside DesktopLauncher.loadSettings(), after the game has loaded
 * info.displayconfig but before LWJGL creates its window.
 *
 * Vanilla rejects every fullscreen resolution larger than the desktop mode
 * reported by AWT. On Retina macOS that "desktop mode" is the logical
 * 1440x900 canvas even though the real 2560x1600 mode is available, so vanilla
 * resets the game to a windowed 1440x900 canvas which macOS then upscales.
 * We restore the real mode after vanilla's check.
 */
@SpirePatch(
        clz = DesktopLauncher.class,
        method = "loadSettings",
        paramtypez = {LwjglApplicationConfiguration.class}
)
public class StartupPatch {
    private static final Logger logger = LogManager.getLogger(FullscreenHD.class.getName());

    /** Snapshot of the file as it was before vanilla's fallback rewrote it. */
    private static volatile DisplayConfig requestedConfig;

    @SpirePrefixPatch
    public static void Prefix(LwjglApplicationConfiguration config) {
        requestedConfig = null;
        try {
            requestedConfig = DisplayConfig.readConfig();
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Could not read display config before vanilla launch: {}", t.toString());
        }
    }

    @SpirePostfixPatch
    public static void Postfix(LwjglApplicationConfiguration config) {
        DisplayConfig original = requestedConfig;
        requestedConfig = null;
        try {
            boolean forceFullscreen = ModConfig.isForceFullscreen();
            boolean requestedFullscreen = original != null && original.getIsFullscreen();
            if (!forceFullscreen && !requestedFullscreen) {
                return;
            }

            DisplayModes.Mode target = DisplayModes.recommend();
            if (target == null) {
                if (original == null) {
                    return;
                }
                target = new DisplayModes.Mode(original.getWidth(), original.getHeight(), 0);
            }

            int fps = original != null ? original.getMaxFPS() : config.foregroundFPS;
            boolean vsync = original != null ? original.getIsVsync() : config.vSyncEnabled;
            int oldWidth = config.width;
            int oldHeight = config.height;
            boolean oldFullscreen = config.fullscreen;

            // Preserve the fullscreen branch that vanilla itself would use,
            // but replace its overly conservative resolution with the real one.
            config.fullscreen = true;
            config.width = target.width;
            config.height = target.height;
            config.backgroundFPS = fps;
            config.foregroundFPS = fps;
            config.vSyncEnabled = vsync;
            config.resizable = false;

            System.setProperty("org.lwjgl.opengl.Display.enableOSXFullscreenModeAPI", "true");
            System.setProperty("org.lwjgl.opengl.Window.undecorated", "false");

            // Settings.initializeDisplay() later re-reads this same file. Keep it
            // in sync with the window we are about to create, otherwise the UI
            // would lay itself out for a different resolution than the framebuffer.
            DisplayConfig.writeDisplayConfigFile(target.width, target.height, fps, true, false, vsync);

            logger.info(
                    "[FullscreenHD] Startup override: requested {}x{} fullscreen={} -> {} (fps={}, vsync={}, forceFullscreen={})",
                    oldWidth, oldHeight, oldFullscreen, target.pretty(), fps, vsync, forceFullscreen);
        } catch (Throwable t) {
            // A visual mod must never prevent the game from starting.
            logger.error("[FullscreenHD] Startup override failed; continuing with vanilla settings", t);
        }
    }
}
