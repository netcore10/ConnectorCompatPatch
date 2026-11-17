package net.netco.connectorcompat.mixin.argus;

import com.argus.config.ArgusConfigHolder;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Argus's "Details: rain/snow" toggle on 26.3 (see ArgusMixinPlugin); also covers the new OIT weather path. */
@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererDetailsMixin {
    @Inject(method = {"render", "renderOit"}, at = @At("HEAD"), cancellable = true)
    private void connectorCompat$hideWeather(CallbackInfo ci) {
        if (!ArgusConfigHolder.get().detailsRainSnowEnabled()) ci.cancel();
    }
}
