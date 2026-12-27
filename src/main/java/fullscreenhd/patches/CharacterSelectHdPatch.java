package fullscreenhd.patches;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.screens.charSelect.CharacterSelectScreen;
import fullscreenhd.FullscreenHD;
import fullscreenhd.ModConfig;
import fullscreenhd.art.SelectArtCache;
import fullscreenhd.art.SelectArtUpscaler;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The character-select screen (and several skin packs) draw their large
 * background portrait with a hard-coded 1920x1200 source rectangle. Merely
 * pointing those packs at a 2560x1600 image would crop it, so this patch
 * temporarily replaces the low-resolution portrait with an enhanced texture,
 * draws the full image over the same 1920x1200 layout rectangle, and hides the
 * original texture for the duration of the base render call.
 *
 * The benchmark mod for this machine (LieRenTV) already ships 2560x1600
 * character-select frames; this brings the other selectable portraits up to
 * the same target resolution without touching any mod files.
 */
@SpirePatch(clz = CharacterSelectScreen.class, method = "render", paramtypez = {SpriteBatch.class})
public class CharacterSelectHdPatch {
    private static final Logger logger = LogManager.getLogger(FullscreenHD.class.getName());
    private static final int MIN_SOURCE_WIDTH = 512;
    private static final int MIN_SOURCE_HEIGHT = 384;

    private static Texture hiddenOriginal;
    private static boolean replacing;
    private static Field bgColorField;
    private static Field bgYOffsetField;

    private static boolean customSilentAnimationActive() {
        if (CardCrawlGame.chosenCharacter != AbstractPlayer.PlayerClass.THE_SILENT) {
            return false;
        }
        // This skin (already 2560x1600 in the installed version) draws its own
        // fullscreen selection animation and must not be covered by us.
        Boolean lieRen = invokeBoolean("lierentv.LieRenFeminizationSkin", "activeOrDefault");
        if (Boolean.TRUE.equals(lieRen)) {
            return true;
        }
        // Kaguya draws its own animated selection frames as well.
        Boolean kaguya = invokeBoolean("kaguya.KaguyaSkin", "active");
        return Boolean.TRUE.equals(kaguya);
    }

    private static Boolean invokeBoolean(String className, String methodName) {
        try {
            Class<?> clazz = Class.forName(className);
            Method method = clazz.getDeclaredMethod(methodName);
            method.setAccessible(true);
            Object value = method.invoke(null);
            return value instanceof Boolean ? (Boolean) value : Boolean.FALSE;
        } catch (Throwable ignored) {
            // Mod not installed, not active, or internals changed: treat as inactive.
            return Boolean.FALSE;
        }
    }

    @SpirePrefixPatch
    public static void Prefix(CharacterSelectScreen screen, SpriteBatch sb) {
        replacing = false;
        hiddenOriginal = null;
        try {
            if (!ModConfig.isHdCharacterSelect()) {
                return;
            }
            Texture background = screen.bgCharImg;
            if (background == null || background.getTextureObjectHandle() == 0) {
                return;
            }
            int width = background.getWidth();
            int height = background.getHeight();
            if (width < MIN_SOURCE_WIDTH || height < MIN_SOURCE_HEIGHT) {
                // Animated select mods sometimes swap in a 1x1 or otherwise
                // empty placeholder while drawing their own animation.
                return;
            }
            if (customSilentAnimationActive()) {
                return;
            }

            Texture highResolution;
            int targetWidth = SelectArtUpscaler.targetWidth();
            if (width >= targetWidth) {
                // Already high-resolution; still draw it ourselves so the base
                // screen does not crop it down to its hard-coded 1920x1200 rect.
                highResolution = background;
            } else {
                highResolution = SelectArtCache.get(background);
                if (highResolution == null) {
                    highResolution = SelectArtUpscaler.upscale(background);
                    if (highResolution == null) {
                        return;
                    }
                    SelectArtCache.put(background, highResolution);
                }
            }

            drawBackground(screen, sb, background, highResolution);
            hiddenOriginal = background;
            replacing = true;
            screen.bgCharImg = null;
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Character-select enhance skipped: {}", t.toString());
            replacing = false;
            hiddenOriginal = null;
        }
    }

    @SpirePostfixPatch
    public static void Postfix(CharacterSelectScreen screen, SpriteBatch sb) {
        if (replacing && hiddenOriginal != null && screen.bgCharImg == null) {
            screen.bgCharImg = hiddenOriginal;
        }
        replacing = false;
        hiddenOriginal = null;
    }

    private static void drawBackground(CharacterSelectScreen screen, SpriteBatch sb,
                                       Texture original, Texture highResolution) {
        float alpha = 1.0f;
        float yOffset = 0.0f;
        try {
            if (bgColorField == null) {
                Field field = CharacterSelectScreen.class.getDeclaredField("bgCharColor");
                field.setAccessible(true);
                bgColorField = field;
            }
            Object value = bgColorField.get(screen);
            if (value instanceof Color) {
                alpha = ((Color) value).a;
            }
            if (bgYOffsetField == null) {
                Field field = CharacterSelectScreen.class.getDeclaredField("bg_y_offset");
                field.setAccessible(true);
                bgYOffsetField = field;
            }
            yOffset = bgYOffsetField.getFloat(screen);
        } catch (Throwable ignored) {
        }

        Color previousColor = sb.getColor();
        float oldR = previousColor.r;
        float oldG = previousColor.g;
        float oldB = previousColor.b;
        float oldA = previousColor.a;
        int sourceWidth = highResolution.getWidth();
        int sourceHeight = highResolution.getHeight();
        try {
            sb.setColor(1.0f, 1.0f, 1.0f, alpha);
            float centerX = Settings.WIDTH / 2.0f;
            float centerY = Settings.HEIGHT / 2.0f;
            if (Settings.isSixteenByTen) {
                sb.draw(highResolution, centerX - 960.0f, centerY - 600.0f,
                        960.0f, 600.0f, 1920.0f, 1200.0f,
                        Settings.scale, Settings.scale, 0.0f,
                        0, 0, sourceWidth, sourceHeight, false, false);
            } else if (Settings.isFourByThree) {
                sb.draw(highResolution, centerX - 960.0f, centerY - 600.0f + yOffset,
                        960.0f, 600.0f, 1920.0f, 1200.0f,
                        Settings.yScale, Settings.yScale, 0.0f,
                        0, 0, sourceWidth, sourceHeight, false, false);
            } else if (Settings.isLetterbox) {
                sb.draw(highResolution, centerX - 960.0f, centerY - 600.0f + yOffset,
                        960.0f, 600.0f, 1920.0f, 1200.0f,
                        Settings.xScale, Settings.xScale, 0.0f,
                        0, 0, sourceWidth, sourceHeight, false, false);
            } else {
                sb.draw(highResolution, centerX - 960.0f, centerY - 600.0f + yOffset,
                        960.0f, 600.0f, 1920.0f, 1200.0f,
                        Settings.scale, Settings.scale, 0.0f,
                        0, 0, sourceWidth, sourceHeight, false, false);
            }
        } finally {
            sb.setColor(oldR, oldG, oldB, oldA);
        }
    }
}
