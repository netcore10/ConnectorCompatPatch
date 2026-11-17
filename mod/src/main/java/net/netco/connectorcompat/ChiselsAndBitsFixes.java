package net.netco.connectorcompat;

import java.lang.reflect.Method;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;

/**
 * Chisels and Bits (26.2 port) has {@code ChiselsAndBitsClient.retrieveRegisteredIconSprites}, which picks its mode and
 * toolbar icons out of the block atlas once it is stitched, but nothing calls it. All icons stay unset: most are missing
 * and the radial tool menu crashes ("Cannot read field width because sip is null"). Call it after each atlas stitch, as
 * intended; it ignores atlases other than the block atlas itself.
 */
final class ChiselsAndBitsFixes {

    private ChiselsAndBitsFixes() {
    }

    static void register(IEventBus modBus) {
        final Method retrieve;
        try {
            retrieve = Class.forName("mod.chiselsandbits.core.ChiselsAndBitsClient")
                .getMethod("retrieveRegisteredIconSprites", net.minecraft.client.renderer.texture.TextureAtlas.class);
        } catch (ReflectiveOperationException e) {
            LogUtils.getLogger().warn("Chisels and Bits icon fix not applied: {}", e.toString());
            return;
        }
        modBus.addListener((TextureAtlasStitchedEvent event) -> {
            try {
                retrieve.invoke(null, event.getAtlas());
            } catch (ReflectiveOperationException e) {
                LogUtils.getLogger().error("Failed to load Chisels and Bits icons", e);
            }
        });
    }
}
