package net.netco.connectorcompat.mixin.argus;

import net.caffeinemc.mods.sodium.client.render.model.QuadViewImpl;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Argus 0.9.1 was built against Sodium 0.9.3-alpha.1 and calls MutableQuadViewImpl#getX/getY/getZ/getTexU/getTexV/getLight/
 * getLightFace. Sodium 0.9.3-beta renamed those to sodium$getX etc. (same signatures), so Argus's CTM, better grass and
 * natural textures crash chunk rendering with NoSuchMethodError, and Argus pins the old alpha (which crashes in the NVIDIA
 * driver at window creation). Add the old names back as plain forwards. Only applied when Sodium lacks them (ArgusMixinPlugin).
 */
@Mixin(QuadViewImpl.class)
public abstract class SodiumQuadViewOldNamesMixin {
    @Shadow public abstract float sodium$getX(int vertex);
    @Shadow public abstract float sodium$getY(int vertex);
    @Shadow public abstract float sodium$getZ(int vertex);
    @Shadow public abstract float sodium$getTexU(int vertex);
    @Shadow public abstract float sodium$getTexV(int vertex);
    @Shadow public abstract int sodium$getLight(int vertex);
    @Shadow public abstract Direction sodium$getLightFace();

    public float getX(int vertex) { return sodium$getX(vertex); }
    public float getY(int vertex) { return sodium$getY(vertex); }
    public float getZ(int vertex) { return sodium$getZ(vertex); }
    public float getTexU(int vertex) { return sodium$getTexU(vertex); }
    public float getTexV(int vertex) { return sodium$getTexV(vertex); }
    public int getLight(int vertex) { return sodium$getLight(vertex); }
    public Direction getLightFace() { return sodium$getLightFace(); }
}
