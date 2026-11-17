package net.netco.connectorcompat.mixin.client;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.resources.VanillaClientListeners;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Locale;

/**
 * Client twin of AddServerReloadListenersEventMixin. Fabric mods add client reload listeners to the resource manager with a
 * mixin (26.3: Create Fly's Flywheel FlwProgramsReloader); NeoForge throws at startup for any listener that isn't a known
 * vanilla one. Give such listeners a stable id from their class instead, so they keep running where they were added.
 */
@Mixin(AddClientReloadListenersEvent.class)
public abstract class AddClientReloadListenersEventMixin {
    @Inject(method = "lookupName", at = @At("HEAD"), cancellable = true)
    private static void connectorCompat$nameMixinAddedListener(PreparableReloadListener listener, CallbackInfoReturnable<Identifier> cir) {
        Class<? extends PreparableReloadListener> type = listener.getClass();
        if (VanillaClientListeners.getNameForClass(type) == null && !type.getPackageName().startsWith("net.minecraft")) {
            // Names must be unique per reload (NeoForge throws on duplicates); a mod can add several listeners of one class
            String path = type.getName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_")
                + "/" + Integer.toHexString(System.identityHashCode(listener));
            cir.setReturnValue(Identifier.fromNamespaceAndPath("fabric_mixin_listener", path));
        }
    }
}
