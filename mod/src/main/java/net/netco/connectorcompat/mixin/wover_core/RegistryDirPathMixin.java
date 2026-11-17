package net.netco.connectorcompat.mixin.wover_core;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge puts a modded data registry's files under its namespace (data/&lt;pack&gt;/&lt;registry namespace&gt;/&lt;registry path&gt;);
 * vanilla and Fabric don't. WorldWeaver (Fabric) registers wover:wover/worldgen/biome_data, biome_modifications,
 * surface_rules, ... and its mods ship them at data/&lt;mod&gt;/wover/worldgen/..., so on NeoForge none of them load: Better End's
 * and Better Nether's land biomes never generate (only their caves, which don't need biome data), and no biome modifications
 * or surface rules apply. Use the unprefixed folder for WorldWeaver's registries, as on Fabric (elements, tags, components).
 * Only applied with the Fabric WorldWeaver (mod wover_core); the NeoForge-native "New Dawn" builds ship NeoForge's layout.
 */
@Mixin(Registries.class)
public abstract class RegistryDirPathMixin {
    @Inject(method = "registryDirPath", at = @At("HEAD"), cancellable = true)
    private static void connectorCompat$woverFabricLayout(ResourceKey<? extends Registry<?>> registryKey, CallbackInfoReturnable<String> cir) {
        if ("wover".equals(registryKey.identifier().getNamespace())) {
            cir.setReturnValue(registryKey.identifier().getPath());
        }
    }
}
