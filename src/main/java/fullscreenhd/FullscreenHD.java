package fullscreenhd;

import basemod.BaseMod;
import basemod.ModLabel;
import basemod.ModLabeledToggleButton;
import basemod.ModPanel;
import basemod.interfaces.PostInitializeSubscriber;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.evacipated.cardcrawl.modthespire.lib.SpireInitializer;
import com.megacrit.cardcrawl.helpers.FontHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@SpireInitializer
public class FullscreenHD implements PostInitializeSubscriber {
    public static final String MOD_NAME = "Fullscreen HD 全屏高清";
    public static final String AUTHOR = "b6x2yqyvsr-dotcom";
    public static final String DESCRIPTION =
            "强制以显示器原生高分辨率全屏运行，并把角色选择界面的低分辨率大立绘在内存中增强到 2560×1600。";
    private static final Logger logger = LogManager.getLogger(FullscreenHD.class.getName());

    public static void initialize() {
        ModConfig.load();
        BaseMod.subscribe(new FullscreenHD());
    }

    @Override
    public void receivePostInitialize() {
        logRuntimeDisplay();
        registerConfigPanel();
    }

    private void logRuntimeDisplay() {
        try {
            Graphics.DisplayMode mode = Gdx.graphics.getDisplayMode();
            logger.info(
                    "[FullscreenHD] Runtime display: window={}x{}, backbuffer={}x{}, mode={}x{}@{}Hz, fullscreen={}",
                    Gdx.graphics.getWidth(), Gdx.graphics.getHeight(),
                    Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight(),
                    mode.width, mode.height, mode.refreshRate, Gdx.graphics.isFullscreen());
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Could not log runtime display: {}", t.toString());
        }
    }

    private void registerConfigPanel() {
        Texture badge = null;
        try {
            badge = new Texture(Gdx.files.classpath("fullscreenhd/badge.png"));
        } catch (Throwable t) {
            logger.warn("[FullscreenHD] Badge texture could not be loaded: {}", t.toString());
        }

        ModPanel panel = new ModPanel();
        float x = 350.0f;

        panel.addUIElement(new ModLabel(
                "Fullscreen HD 全屏高清",
                x, 760.0f, Color.WHITE, FontHelper.buttonLabelFont, panel, label -> {}));
        panel.addUIElement(new ModLabel(
                "启动时强制使用显示器支持的最高同比例全屏分辨率。",
                x, 715.0f, Color.LIGHT_GRAY, FontHelper.charDescFont, panel, label -> {}));
        panel.addUIElement(new ModLabel(
                "角色选择界面的大立绘低于 2560×1600 时，也会在内存中实时增强到 2560×1600。",
                x, 685.0f, Color.LIGHT_GRAY, FontHelper.charDescFont, panel, label -> {}));

        DisplayModes.Mode recommended = DisplayModes.recommend();
        if (recommended != null) {
            panel.addUIElement(new ModLabel(
                    "当前显示器推荐全屏分辨率：" + recommended.pretty(),
                    x, 650.0f, Color.CYAN, FontHelper.charDescFont, panel, label -> {}));
        }

        ModLabeledToggleButton fullscreenToggle = new ModLabeledToggleButton(
                "每次启动强制全屏（最高分辨率）",
                "开启：启动时强制切到最高同比例全屏分辨率。关闭：只有游戏内已设为全屏时才升级分辨率，窗口模式保持不变。",
                x, 570.0f, Color.WHITE, FontHelper.buttonLabelFont,
                ModConfig.isForceFullscreen(), panel,
                label -> {},
                button -> ModConfig.setForceFullscreen(button.enabled));
        panel.addUIElement(fullscreenToggle);

        ModLabeledToggleButton selectToggle = new ModLabeledToggleButton(
                "角色选择立绘增强（2560×1600）",
                "进入角色选择界面时，把低于 2560×1600 的大立绘在内存中重采样到 2560×1600 后绘制；不修改任何 mod 文件。LieRenTV 的 2560 选人动画不受影响。",
                x, 500.0f, Color.WHITE, FontHelper.buttonLabelFont,
                ModConfig.isHdCharacterSelect(), panel,
                label -> {},
                button -> ModConfig.setHdCharacterSelect(button.enabled));
        panel.addUIElement(selectToggle);

        panel.addUIElement(new ModLabel(
                "全屏设置下次启动生效；立绘增强在下次进入角色选择界面时生效。",
                x, 425.0f, Color.LIGHT_GRAY, FontHelper.charDescFont, panel, label -> {}));
        panel.addUIElement(new ModLabel(
                "关闭全屏开关后，请先在游戏设置中切换为窗口模式，再重启游戏。",
                x, 395.0f, Color.LIGHT_GRAY, FontHelper.charDescFont, panel, label -> {}));

        BaseMod.registerModBadge(badge, MOD_NAME, AUTHOR, DESCRIPTION, panel);
        logger.info("[FullscreenHD] Config panel registered");
    }
}
