package fullscreenhd.art;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.glutils.FileTextureData;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.megacrit.cardcrawl.core.Settings;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * One-off CPU enhancer used when the character-select screen wants to show
 * a background that is smaller than the target resolution (1920x1200 is the
 * norm for Slay the Spire skin packs). It performs a high-quality bicubic
 * resample plus a mild unsharp pass on the render thread, then uploads the
 * result as a regular libGDX texture. Nothing is written to the game or mod
 * files.
 */
public final class SelectArtUpscaler {
    /** Never produce something narrower than this (the user's native panel width). */
    public static final int MIN_TARGET_WIDTH = 2560;
    public static final int MAX_TARGET_WIDTH = 4096;
    private static final Logger logger = LogManager.getLogger(SelectArtUpscaler.class.getName());
    private static final float SHARPEN_AMOUNT = 0.30f;
    private static Field pixmapDataField;

    private SelectArtUpscaler() {
    }

    public static int targetWidth() {
        int width = Settings.WIDTH > 0 ? Settings.WIDTH : MIN_TARGET_WIDTH;
        return Math.max(MIN_TARGET_WIDTH, Math.min(MAX_TARGET_WIDTH, width));
    }

    /**
     * @return a new high-resolution texture, or {@code null} if this texture
     *         could not be read or is already at/above the target width.
     */
    public static Texture upscale(Texture source) {
        if (source == null) {
            return null;
        }
        int targetWidth = targetWidth();
        if (source.getWidth() >= targetWidth) {
            return null;
        }

        BufferedImage image;
        try {
            image = readImage(source);
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Could not read character-select art {}x{} for upscaling: {}",
                    source.getWidth(), source.getHeight(), t.toString());
            return null;
        }
        if (image == null) {
            logger.warn("[FullscreenHD] Character-select art {}x{} has an unsupported texture source and was left untouched",
                    source.getWidth(), source.getHeight());
            return null;
        }
        if (image.getWidth() >= targetWidth) {
            return null;
        }

        try {
            int targetHeight = Math.max(1, Math.round(image.getHeight() * (targetWidth / (float) image.getWidth())));
            boolean hasAlpha = image.getColorModel().hasAlpha();
            BufferedImage scaled = scale(image, targetWidth, targetHeight, hasAlpha);
            if (!hasAlpha) {
                sharpen(scaled, SHARPEN_AMOUNT);
            }
            Texture texture = toTexture(scaled);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            logger.info("[FullscreenHD] Character-select art upscaled in memory: {}x{} -> {}x{} ({})",
                    image.getWidth(), image.getHeight(), targetWidth, targetHeight, sourceDescription(source));
            return texture;
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Character-select art upscale failed: {}", t.toString());
            return null;
        }
    }

    private static String sourceDescription(Texture source) {
        try {
            TextureData data = source.getTextureData();
            if (data instanceof FileTextureData) {
                FileHandle handle = ((FileTextureData) data).getFileHandle();
                if (handle != null) {
                    return handle.path();
                }
            }
        } catch (Throwable ignored) {
        }
        return "pixmap";
    }

    private static BufferedImage readImage(Texture source) {
        TextureData data = source.getTextureData();
        if (data == null) {
            return null;
        }
        if (data instanceof FileTextureData) {
            try {
                FileHandle handle = ((FileTextureData) data).getFileHandle();
                if (handle != null) {
                    BufferedImage img = ImageIO.read(handle.read());
                    if (img != null) {
                        // If some other mod replaced the texture data with a different image,
                        // only trust the file when its dimensions match the GPU texture.
                        if (img.getWidth() == source.getWidth() && img.getHeight() == source.getHeight()) {
                            return img;
                        }
                    }
                }
            } catch (Throwable t) {
                logger.debug("[FullscreenHD] File-based character-select art read failed, trying Pixmap data: {}", t.toString());
            }
        }
        if (data instanceof PixmapTextureData) {
            try {
                if (pixmapDataField == null) {
                    Field field = PixmapTextureData.class.getDeclaredField("pixmap");
                    field.setAccessible(true);
                    pixmapDataField = field;
                }
                Pixmap pixmap = (Pixmap) pixmapDataField.get(data);
                if (pixmap != null
                        && pixmap.getWidth() == source.getWidth() && pixmap.getHeight() == source.getHeight()) {
                    return fromPixmap(pixmap);
                }
            } catch (Throwable t) {
                logger.debug("[FullscreenHD] Could not read PixmapTextureData: {}", t.toString());
            }
        }
        return null;
    }

    private static BufferedImage fromPixmap(Pixmap pixmap) {
        int width = pixmap.getWidth();
        int height = pixmap.getHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgba = pixmap.getPixel(x, y);
                int argb = ((rgba & 0xff) << 24) | ((rgba >>> 8) & 0xffffff);
                row[x] = argb;
            }
            image.setRGB(0, y, width, 1, row, 0, width);
        }
        return image;
    }

    private static BufferedImage scale(BufferedImage source, int width, int height, boolean preserveAlpha) {
        BufferedImage dest = new BufferedImage(width, height,
                preserveAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = dest.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return dest;
    }

    private static void sharpen(BufferedImage image, float amount) {
        BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        float side = -amount / 4.0f;
        float[] kernel = new float[] {
                0.0f, side, 0.0f,
                side, 1.0f + amount, side,
                0.0f, side, 0.0f
        };
        BufferedImageOp op = new ConvolveOp(new Kernel(3, 3, kernel), ConvolveOp.EDGE_NO_OP, null);
        op.filter(image, result);
        // Copy back so callers keep the same instance.
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.drawImage(result, 0, 0, null);
        } finally {
            graphics.dispose();
        }
    }

    private static Texture toTexture(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        try {
            ByteBuffer buffer = pixmap.getPixels();
            buffer.clear();
            int[] row = new int[width];
            for (int y = 0; y < height; y++) {
                image.getRGB(0, y, width, 1, row, 0, width);
                for (int x = 0; x < width; x++) {
                    int argb = row[x];
                    buffer.put((byte) ((argb >>> 16) & 0xff));
                    buffer.put((byte) ((argb >>> 8) & 0xff));
                    buffer.put((byte) (argb & 0xff));
                    buffer.put((byte) ((argb >>> 24) & 0xff));
                }
            }
            buffer.flip();
            Texture texture = new Texture(pixmap);
            return texture;
        } finally {
            pixmap.dispose();
        }
    }
}
