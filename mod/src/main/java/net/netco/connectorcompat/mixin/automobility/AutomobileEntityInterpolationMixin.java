package net.netco.connectorcompat.mixin.automobility;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Other players' cars jump between positions (and their engine sound warbles) on a server: Automobility's old
 * {@code lerpTo} smoothing is never called, positions arrive through {@code Entity#moveOrInterpolateTo}, which teleports
 * entities without an interpolation handler. Give the car one like vanilla boats (26.3: {@code createInterpolationHandler}),
 * spread over the car's update interval + 1 ticks (what its old lerp used). Cancelled while this client drives it.
 */
@Mixin(targets = "io.github.foundationgames.automobility.entity.AutomobileEntity")
public abstract class AutomobileEntityInterpolationMixin extends Entity {
    private AutomobileEntityInterpolationMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, this.getType().updateInterval() + 1);
    }

    @Inject(method = "positionTrackingTick", at = @At("HEAD"))
    private void connectorCompat$stopWhenDriving(CallbackInfo ci) {
        if (this.isLocalInstanceAuthoritative()) this.getInterpolation().cancel();
    }
}
