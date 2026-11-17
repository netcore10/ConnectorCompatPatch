package net.netco.connectorcompat;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.Config;

import com.mojang.logging.LogUtils;

/**
 * Argus 0.9.1's WeatherEffectRendererDetailsMixin still has 26.2's render(Vec3, WeatherRenderState) arguments; 26.3's
 * WeatherEffectRenderer#render takes (WeatherRenderState, RenderPass), so the game crashes on start. Argus is a NeoForge
 * mod, so Connector's patch rules can't reach it. Mixin loads every config's plugin before preparing any config, and this
 * config prepares first (priority), so wrap Argus's own plugin to skip that one mixin; mixin.argus replaces it.
 */
public class ArgusMixinPlugin extends RequiredModMixinPlugin {
    private static final String ARGUS_CONFIG = "argus.client.mixins.json";
    private static final String BROKEN_MIXIN = "com.argus.client.mixin.WeatherEffectRendererDetailsMixin";
    private boolean wrapped;

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!wrapped) {
            wrapped = true;
            skipBrokenArgusMixin();
        }
        return super.shouldApplyMixin(targetClassName, mixinClassName);
    }

    private static void skipBrokenArgusMixin() {
        for (Config config : Mixins.getConfigs()) {
            if (!ARGUS_CONFIG.equals(config.getName())) continue;
            try {
                IMixinConfig mixinConfig = config.getConfig();
                Field handleField = mixinConfig.getClass().getDeclaredField("plugin");
                handleField.setAccessible(true);
                Object handle = handleField.get(mixinConfig);
                Field pluginField = handle.getClass().getDeclaredField("plugin");
                pluginField.setAccessible(true);
                pluginField.set(handle, new SkippingPlugin((IMixinConfigPlugin) pluginField.get(handle)));
            } catch (ReflectiveOperationException | RuntimeException e) {
                LogUtils.getLogger().warn("Argus weather fix not applied: {}", e.toString());
            }
        }
    }

    private record SkippingPlugin(IMixinConfigPlugin delegate) implements IMixinConfigPlugin {
        @Override public boolean shouldApplyMixin(String target, String mixin) {
            return !BROKEN_MIXIN.equals(mixin) && delegate.shouldApplyMixin(target, mixin);
        }
        @Override public void onLoad(String mixinPackage) { delegate.onLoad(mixinPackage); }
        @Override public String getRefMapperConfig() { return delegate.getRefMapperConfig(); }
        @Override public void acceptTargets(Set<String> mine, Set<String> others) { delegate.acceptTargets(mine, others); }
        @Override public List<String> getMixins() { return delegate.getMixins(); }
        @Override public void preApply(String t, ClassNode n, String m, IMixinInfo i) { delegate.preApply(t, n, m, i); }
        @Override public void postApply(String t, ClassNode n, String m, IMixinInfo i) { delegate.postApply(t, n, m, i); }
    }
}
