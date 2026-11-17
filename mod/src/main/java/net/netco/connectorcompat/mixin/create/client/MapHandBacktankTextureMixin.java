package net.netco.connectorcompat.mixin.create.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.equipment.armor.NetheriteBacktankFirstPersonRenderer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Replaces Create Fly's FirstPersonHandsAndItemsRendererMixin#getMapHandTexture (netherite backtank arm texture on the map
 * hand). Its @Local AvatarRenderState needs Mixin to generate the method's local variable table, which fails on 26.3
 * ("Could not locate method metadata for renderPlayerHand"). Same logic, reading the state from the method's argument.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class MapHandBacktankTextureMixin {
    @WrapOperation(method = "renderPlayerHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/ClientAsset$Texture;texturePath()Lnet/minecraft/resources/Identifier;"))
    private Identifier connectorCompat$backtankHandTexture(ClientAsset.Texture texture, Operation<Identifier> original,
                                                          PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidArm arm, PlayerRenderState playerState) {
        Identifier backtank = NetheriteBacktankFirstPersonRenderer.getHandTexture(playerState.avatarRenderState);
        return backtank != null ? backtank : original.call(texture);
    }
}
