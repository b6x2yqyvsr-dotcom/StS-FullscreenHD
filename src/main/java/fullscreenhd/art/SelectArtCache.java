package fullscreenhd.art;

import com.badlogic.gdx.graphics.Texture;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small LRU cache of enhanced character-select backgrounds. Four entries at
 * 2560x1600 RGBA are roughly 64 MB of GPU memory, enough to move between the
 * four base characters without redoing the resample work, while still
 * returning the memory when the player cycles through every skin.
 */
public final class SelectArtCache {
    private static final int MAX_ENTRIES = 4;
    private static final Map<Texture, Texture> CACHE =
            new LinkedHashMap<Texture, Texture>(8, 0.75f, true);

    private SelectArtCache() {
    }

    public static Texture get(Texture source) {
        return CACHE.get(source);
    }

    public static void put(Texture source, Texture highResolution) {
        if (source == null || highResolution == null) {
            return;
        }
        CACHE.put(source, highResolution);
        while (CACHE.size() > MAX_ENTRIES) {
            Iterator<Map.Entry<Texture, Texture>> it = CACHE.entrySet().iterator();
            if (!it.hasNext()) {
                break;
            }
            Map.Entry<Texture, Texture> eldest = it.next();
            it.remove();
            Texture old = eldest.getValue();
            if (old != null && old != highResolution && old.getTextureObjectHandle() != 0) {
                try {
                    old.dispose();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static void clear() {
        for (Texture texture : CACHE.values()) {
            if (texture != null && texture.getTextureObjectHandle() != 0) {
                try {
                    texture.dispose();
                } catch (Throwable ignored) {
                }
            }
        }
        CACHE.clear();
    }
}
