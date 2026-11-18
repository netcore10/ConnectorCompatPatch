package net.netco.connectorcompat.mixin.railways;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.netco.connectorcompat.RailwaysFixes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

/**
 * Steam 'n' Rails builds an entity's attributes the moment the entity registers. With Biomes O' Plenty installed, its
 * BOP track compat registers during vanilla's block bootstrap, which loads CRItems -> CREntities -> the conductor's
 * attributes before NeoForge's own attributes (swim_speed, added to every living entity) are bound: "Trying to access
 * unbound value: neoforge:swim_speed" at startup. Build them in EntityAttributeCreationEvent instead, where NeoForge
 * expects them.
 */
@Mixin(targets = "com.railwayteam.railways.shim.registrate.builders.EntityBuilder")
public abstract class EntityBuilderAttributesMixin {
    @Shadow
    private Supplier<AttributeSupplier.Builder> attributes;

    @WrapOperation(method = "register", at = @At(value = "INVOKE", target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;"), allow = 1)
    private Object connectorCompat$skipEarlyAttributes(Supplier<?> supplier, Operation<Object> original) {
        return null;
    }

    @WrapOperation(method = "register", at = @At(value = "INVOKE",
        target = "Lnet/fabricmc/fabric/api/object/builder/v1/entity/FabricDefaultAttributeRegistry;register(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ai/attributes/AttributeSupplier$Builder;)V"),
        allow = 1)
    private void connectorCompat$deferAttributes(EntityType<?> type, AttributeSupplier.Builder unbuilt, Operation<Void> original) {
        RailwaysFixes.defer(type, this.attributes);
    }
}
