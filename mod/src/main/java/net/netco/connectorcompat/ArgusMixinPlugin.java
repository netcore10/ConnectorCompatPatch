package net.netco.connectorcompat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import com.mojang.logging.LogUtils;

/**
 * Argus 0.9.1's WeatherEffectRendererDetailsMixin still has 26.2's render(Vec3, WeatherRenderState) arguments; 26.3's
 * WeatherEffectRenderer#render takes (WeatherRenderState, RenderPass), so the game crashes on start. Argus is a NeoForge
 * mod, so Connector's patch rules can't reach it. Mixin calls acceptTargets on every config plugin after all configs are
 * prepared and before anything is applied: take that one prepared mixin back out of Argus's config there, with Mixin's own
 * MixinConfig#removeMixin. mixin.argus.WeatherEffectRendererDetailsMixin replaces it.
 */
public class ArgusMixinPlugin extends RequiredModMixinPlugin {
    private static final String ARGUS_CONFIG = "argus.client.mixins.json";
    private static final String BROKEN_MIXIN = "com.argus.client.mixin.WeatherEffectRendererDetailsMixin";

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        try {
            // Mixins.getConfigs() is emptied once configs are selected; the processor holds them
            Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            Object processor = field(transformer, "processor");
            for (String list : new String[]{"pendingConfigs", "configs"}) {
                for (Object config : (List<?>) field(processor, list)) {
                    if (ARGUS_CONFIG.equals(((IMixinConfig) config).getName())) skipBrokenMixin(config);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogUtils.getLogger().warn("Argus weather fix not applied: {}", e.toString());
        }
    }

    private static void skipBrokenMixin(Object mixinConfig) throws ReflectiveOperationException {
        Method remove = mixinConfig.getClass().getDeclaredMethod("removeMixin", Class.forName("org.spongepowered.asm.mixin.transformer.MixinInfo"));
        remove.setAccessible(true);
        List<?> mixins = (List<?>) field(mixinConfig, "mixins");
        for (Object info : List.copyOf(mixins)) {
            if (BROKEN_MIXIN.equals(((IMixinInfo) info).getClassName())) {
                remove.invoke(mixinConfig, info);
                mixins.remove(info);
                LogUtils.getLogger().info("Skipped Argus's 26.2 weather mixin; connector_compat_patch replaces it");
            }
        }
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        Field f = owner.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner);
    }
}
