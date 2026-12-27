package fullscreenhd;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl.LwjglApplicationConfiguration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Chooses the best fullscreen display mode using the same mode table the game
 * itself uses for its resolution dropdown. On a Retina Mac, AWT reports the
 * current desktop mode as 1440x900 while the mode table also contains the real
 * 2560x1600 panel mode; the vanilla launcher throws the latter away because it
 * compares every requested fullscreen size against the tiny desktop mode.
 */
public final class DisplayModes {
    private static final Logger logger = LogManager.getLogger(DisplayModes.class.getName());

    private DisplayModes() {
    }

    public static final class Mode {
        public final int width;
        public final int height;
        public final int refreshRate;

        public Mode(int width, int height, int refreshRate) {
            this.width = width;
            this.height = height;
            this.refreshRate = refreshRate;
        }

        public String pretty() {
            return width + " × " + height + (refreshRate > 0 ? " @ " + refreshRate + "Hz" : "");
        }
    }

    /**
     * @return the highest-resolution mode that keeps the current desktop aspect
     *         ratio, or {@code null} if AWT cannot provide display information.
     */
    public static Mode recommend() {
        try {
            Graphics.DisplayMode desktop = LwjglApplicationConfiguration.getDesktopDisplayMode();
            Graphics.DisplayMode[] modes = LwjglApplicationConfiguration.getDisplayModes();
            if (desktop == null) {
                return null;
            }
            if (modes == null || modes.length == 0) {
                return new Mode(desktop.width, desktop.height, desktop.refreshRate);
            }

            double desktopAspect = (double) desktop.width / (double) desktop.height;
            Mode best = null;
            long bestArea = -1L;

            for (Graphics.DisplayMode mode : modes) {
                if (mode == null || mode.width < 640 || mode.height < 480) {
                    continue;
                }
                double aspect = (double) mode.width / (double) mode.height;
                // Keep the desktop aspect so the game's native 16:10 / 16:9
                // layout stays intact instead of introducing letterboxing.
                if (Math.abs(aspect - desktopAspect) > 0.02d) {
                    continue;
                }
                long area = (long) mode.width * (long) mode.height;
                if (best == null || area > bestArea
                        || (area == bestArea && isCloserRefresh(mode, best, desktop))) {
                    best = new Mode(mode.width, mode.height, mode.refreshRate);
                    bestArea = area;
                }
            }

            if (best == null) {
                // No same-aspect mode: keep the current desktop resolution
                // rather than guessing a shape the UI was not laid out for.
                return new Mode(desktop.width, desktop.height, desktop.refreshRate);
            }
            return best;
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Could not enumerate display modes: {}", t.toString());
            return null;
        }
    }

    private static boolean isCloserRefresh(Graphics.DisplayMode candidate, Mode currentBest,
                                           Graphics.DisplayMode desktop) {
        int candidateDelta = Math.abs(candidate.refreshRate - desktop.refreshRate);
        int bestDelta = Math.abs(currentBest.refreshRate - desktop.refreshRate);
        return candidateDelta < bestDelta;
    }
}
