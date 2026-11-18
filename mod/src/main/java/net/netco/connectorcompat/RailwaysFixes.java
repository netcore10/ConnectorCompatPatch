package net.netco.connectorcompat;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Steam 'n' Rails entity attributes, deferred by mixin.railways.EntityBuilderAttributesMixin. */
public final class RailwaysFixes {
    private record Deferred(EntityType<?> type, Supplier<AttributeSupplier.Builder> attributes) {
    }

    private static final List<Deferred> DEFERRED = new ArrayList<>();

    private RailwaysFixes() {
    }

    public static synchronized void defer(EntityType<?> type, Supplier<AttributeSupplier.Builder> attributes) {
        DEFERRED.add(new Deferred(type, attributes));
    }

    @SuppressWarnings("unchecked")
    static void register(IEventBus modBus) {
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            synchronized (RailwaysFixes.class) {
                DEFERRED.forEach(d -> e.put((EntityType<? extends LivingEntity>) d.type(), d.attributes().get().build()));
            }
        });
    }
}
