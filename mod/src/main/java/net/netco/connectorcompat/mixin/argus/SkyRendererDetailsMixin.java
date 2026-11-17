package net.netco.connectorcompat.mixin.argus;

import com.argus.client.customsky.CustomSkyRuntime;
import com.argus.config.ArgusConfig;
import com.argus.config.ArgusConfigHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3 versions of Argus 0.9.1's SkyRendererDetailsMixin and SkyRendererCustomSkyMixin (see ArgusMixinPlugin): 26.3 added
 * a RenderPass first argument to SkyRenderer's sky/sun/moon/stars methods, so Argus's handlers crash the game. Same
 * behavior: Argus's "Details" sky toggles, and its custom overworld sky drawn after the sun, moon and stars.
 */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererDetailsMixin {
    @Inject(method = {"renderSkyDisc", "renderEndSky", "renderSunriseAndSunset"}, at = @At("HEAD"), cancellable = true)
    private void connectorCompat$hideSky(CallbackInfo ci) {
        if (!ArgusConfigHolder.get().detailsSkyEnabled()) ci.cancel();
    }

    @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
    private void connectorCompat$hideSun(CallbackInfo ci) {
        ArgusConfig config = ArgusConfigHolder.get();
        if (!config.detailsSkyEnabled() || !config.detailsSunEnabled()) ci.cancel();
    }

    @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true)
    private void connectorCompat$hideMoon(CallbackInfo ci) {
        ArgusConfig config = ArgusConfigHolder.get();
        if (!config.detailsSkyEnabled() || !config.detailsMoonEnabled()) ci.cancel();
    }

    @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true)
    private void connectorCompat$hideStars(CallbackInfo ci) {
        ArgusConfig config = ArgusConfigHolder.get();
        if (!config.detailsSkyEnabled() || !config.detailsStarsEnabled()) ci.cancel();
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("TAIL"))
    private void connectorCompat$customSky(RenderPass renderPass, PoseStack poseStack, float a, float b, float c, MoonPhase moonPhase,
                                           float d, float e, CallbackInfo ci) {
        CustomSkyRuntime.renderOverworld(poseStack, d); // same argument Argus passes (the first float after the moon phase)
    }
}
