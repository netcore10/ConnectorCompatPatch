package net.netco.connectorcompat.mixin.create.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.zurrtum.create.client.flywheel.backend.gl.buffer.GlBufferType;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Create Fly bundles its own Flywheel, whose GlStateManager#_glBindBuffer hook throws for any buffer target it doesn't
 * know. Other mods bind such targets too: Crankshaft's Distant Horizons renderer binds GL_PARAMETER_BUFFER (0x80EE) and
 * crashes the game. Crankshaft's own Flywheel skips untracked targets; do the same here (see FlywheelGlStateTrackerMixin).
 */
@Mixin(GlBufferType.class)
public abstract class FlywheelGlBufferTypeMixin {
    // Flywheel builds a new exception for every rejected bind (every frame with Distant Horizons); ask once per target.
    // Render thread only.
    @Unique
    private static final IntSet connectorCompat$untracked = new IntOpenHashSet();

    @WrapMethod(method = "fromTarget")
    private static GlBufferType connectorCompat$unknownTargetIsUntracked(int target, Operation<GlBufferType> original) {
        if (connectorCompat$untracked.contains(target)) return null;
        try {
            return original.call(target);
        } catch (IllegalArgumentException e) {
            connectorCompat$untracked.add(target);
            return null;
        }
    }
}
