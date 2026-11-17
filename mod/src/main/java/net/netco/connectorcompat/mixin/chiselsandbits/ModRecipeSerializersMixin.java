package net.netco.connectorcompat.mixin.chiselsandbits;

import java.util.function.Supplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Chisels and Bits (26.2 port) builds its special recipe serializers with {@code StreamCodec.unit(factory.get())}. A unit
 * codec only encodes that exact object, but every loaded recipe is a new instance, so sending recipes to a joining player
 * fails ("Can't encode BagDyeing@..., expected BagDyeing@...") and disconnects them, even in singleplayer.
 * <p>
 * These recipes carry no data: write nothing and create a fresh one when reading.
 */
@Mixin(targets = "mod.chiselsandbits.registry.ModRecipeSerializers")
public abstract class ModRecipeSerializersMixin {

    @Inject(method = "simple", at = @At("HEAD"), cancellable = true)
    private static <T extends CustomRecipe> void connectorCompat$statelessStreamCodec(Supplier<T> factory, CallbackInfoReturnable<RecipeSerializer<T>> cir) {
        cir.setReturnValue(new RecipeSerializer<>(MapCodec.unit(factory), StreamCodec.of((buffer, recipe) -> {}, buffer -> factory.get())));
    }
}
