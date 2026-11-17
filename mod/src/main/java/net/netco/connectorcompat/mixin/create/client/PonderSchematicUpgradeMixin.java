package net.netco.connectorcompat.mixin.create.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Ponder loads scene structures straight into StructureTemplate#load without upgrading them, unlike vanilla's TemplateSource.
 * Addons ship structures saved by older Minecraft (Hypertubes: 1.21.1, data version 3955); on 26.3 those load as an empty
 * scene (UI only, no floor or blocks). Upgrade them to the current version first, exactly like vanilla does.
 */
@Mixin(targets = "com.zurrtum.create.client.ponder.foundation.registration.PonderSceneRegistry")
public abstract class PonderSchematicUpgradeMixin {
    @ModifyArg(method = "loadSchematic(Ljava/io/InputStream;)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;load(Lnet/minecraft/core/HolderGetter;Lnet/minecraft/nbt/CompoundTag;)V"),
        index = 1)
    private static CompoundTag connectorCompat$upgradeSchematic(CompoundTag tag) {
        return DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), tag, NbtUtils.getDataVersion(tag, 500));
    }
}
