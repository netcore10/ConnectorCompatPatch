package net.netco.connectorcompat.plugin;

import org.sinytra.adapter.api.MethodPatch;
import org.sinytra.connector.transformer.api.PatchRegistrar;
import org.sinytra.connector.transformer.api.TransformerContext;
import org.sinytra.connector.transformer.api.TransformerIds;
import org.sinytra.connector.transformer.api.TransformerPlugin;
import org.sinytra.connector.transformer.api.TransformerRegistrar;

import java.util.List;
import java.util.Set;

/**
 * Fixes the Create Fly (Fabric) mixins that NeoForge's patches break and Connector's Adapter can't remap.
 * Retargets the ones whose handler still fits; disables the rest, which the nested NeoForge mod reimplements.
 * Each mod's patches are only registered while Connector transforms that mod (by Fabric mod id).
 */
public class ConnectorCompatPlugin implements TransformerPlugin {
    static {
        // Connector creates its plugins before it first reads the clean game jar; fix that jar's cache on servers first
        ServerGameJarFix.run();
    }

    private static final String CREATE_FLY_ID = "create";

    private static final String GET_SOUND_TYPE = "Lnet/minecraft/world/level/block/state/BlockState;getSoundType()Lnet/minecraft/world/level/block/SoundType;";
    private static final String BLOCK_GET_FRICTION ="Lnet/minecraft/world/level/block/Block;getFriction()F";
    private static final String DESTROY_BLOCK ="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;destroyBlock(Lnet/minecraft/core/BlockPos;)Z";

    // NeoForge's lambda also captures its LeftClickBlock event
    private static final String NEO_START_DESTROY_LAMBDA = "lambda$startDestroyBlock$1(Lnet/minecraft/world/level/block/state/BlockState;"
        + "Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;Lnet/minecraft/core/BlockPos;"
        + "Lnet/minecraft/core/Direction;I)Lnet/minecraft/network/protocol/Packet;";
    // NeoForge's addMainPass overload adds a Matrix4fc capture to the main-pass lambda
    private static final String NEO_MAIN_PASS_LAMBDA = "lambda$addMainPass$0(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
        + "Lnet/minecraft/client/renderer/state/level/LevelRenderState;Lnet/minecraft/util/profiling/ProfilerFiller;"
        + "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/resource/ResourceHandle;"
        + "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/blaze3d/resource/ResourceHandle;"
        + "Lcom/mojang/blaze3d/resource/ResourceHandle;Lcom/mojang/blaze3d/resource/ResourceHandle;Lcom/mojang/blaze3d/resource/ResourceHandle;)V";

    private static final String COMPOSTABLES_CONTAINS = "Lit/unimi/dsi/fastutil/objects/Object2FloatMap;containsKey(Ljava/lang/Object;)Z";

    // BCLib ComposterBlockMixin / ComposterInputContainerMixin wrap COMPOSTABLES lookups that NeoForge replaced with its
    // compostables data map (all behind ComposterBlock#getValue) -> mixin.bclib.ComposterBlockCompostablesMixin
    private static final List<MethodPatch> BCLIB_PATCHES = List.of(
        MethodPatch.builder()
            .targetClass("net/minecraft/world/level/block/ComposterBlock")
            .targetMethod("useItemOn", "insertItem")
            .targetInjectionPoint("INVOKE", COMPOSTABLES_CONTAINS)
            .disable()
            .build(),
        MethodPatch.builder()
            .targetClass("net/minecraft/world/level/block/ComposterBlock$InputContainer")
            .targetMethod("canPlaceItemThroughFace")
            .targetInjectionPoint("INVOKE", COMPOSTABLES_CONTAINS)
            .disable()
            .build()
    );
    // WorldWeaver WorldLoaderMixin#wover_captureWorldgenRegistries: NeoForge's lambda takes its arguments in another order
    // -> mixin.wover_events.WorldLoaderRegistryReadyMixin
    private static final List<MethodPatch> WOVER_EVENTS_PATCHES = List.of(
        MethodPatch.builder()
            .targetClass("net/minecraft/server/WorldLoader")
            .targetMethod("lambda$load$1")
            .targetInjectionPoint("HEAD", null)
            .disable()
            .build()
    );
    // WorldWeaver ModelProviderMixin#wover_notExcluded: data generation only (never runs in game); NeoForge's target lambda
    // is an instance method, the static handler can't apply
    private static final List<MethodPatch> WOVER_BLOCK_PATCHES = List.of(
        MethodPatch.builder()
            .targetClass("net/minecraft/client/data/models/ModelProvider$BlockStateGeneratorCollector")
            .targetMethod("lambda$validate$0")
            .targetInjectionPoint("INVOKE", "Ljava/util/Map;containsKey(Ljava/lang/Object;)Z")
            .disable()
            .build()
    );

    @Override
    public String name() {
        return "connector_compat_patch";
    }

    @Override
    public void registerPatches(PatchRegistrar registrar, TransformerContext context) {
        String modId = context.candidateJar().modMetadata().getId();
        switch (modId) {
            case "bclib" -> registrar.add(BCLIB_PATCHES);
            case "wover-events" -> registrar.add(WOVER_EVENTS_PATCHES);
            case "wover-block" -> registrar.add(WOVER_BLOCK_PATCHES);
            default -> {}
        }
        if (!CREATE_FLY_ID.equals(modId)) {
            return;
        }
        registrar.add(List.of(
            // --- Retargeted: handler unchanged, only the target lambda's descriptor differs on NeoForge ---
            // MultiPlayerGameModeMixin#onLeftClick2 (clipboard left-click paste)
            MethodPatch.builder()
                .targetClass("net/minecraft/client/multiplayer/MultiPlayerGameMode")
                .targetMethod("lambda$startDestroyBlock$1")
                .targetInjectionPoint("INVOKE", DESTROY_BLOCK)
                .modifyTarget(NEO_START_DESTROY_LAMBDA)
                .build(),
            // LevelRendererMixin#flywheel$beforeSolid / flywheel$beforeTranslucent
            MethodPatch.builder()
                .targetClass("net/minecraft/client/renderer/LevelRenderer")
                .targetMethod("lambda$addMainPass$0")
                .modifyTarget(NEO_MAIN_PASS_LAMBDA)
                .build(),

            // --- Disabled: reimplemented natively in the nested mod ---
            // ServerPlayerGameModeMixin#removeBlock -> ServerPlayerGameModeBreakControlMixin
            MethodPatch.builder()
                .targetClass("net/minecraft/server/level/ServerPlayerGameMode")
                .targetMethod("destroyBlock")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z")
                .disable()
                .build(),
            // FirstPersonHandsAndItemsRendererMixin#getMapHandTexture: its @Local can't be resolved on 26.3
            // -> mixin.create.client.MapHandBacktankTextureMixin
            MethodPatch.builder()
                .targetClass("net/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer")
                .targetMethod("renderPlayerHand")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/core/ClientAsset$Texture;texturePath()Lnet/minecraft/resources/Identifier;")
                .disable()
                .build(),
            // LivingEntityMixin#breatheInLava: wraps isEyeInFluid in baseTick, which NeoForge 26.3 compiles out
            // -> CreateFixes#onLivingBreathe (LivingBreatheEvent)
            MethodPatch.builder()
                .targetClass("net/minecraft/world/entity/LivingEntity")
                .targetMethod("baseTick")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z")
                .disable()
                .build(),
            // LevelEventHandlerMixin#getBreakSound and LivingEntityMixin#getBlockFallSound -> BlockSoundControlMixin
            MethodPatch.builder()
                .targetClass("net/minecraft/client/renderer/LevelEventHandler")
                .targetMethod("levelEvent")
                .targetInjectionPoint("INVOKE", GET_SOUND_TYPE)
                .disable()
                .build(),
            MethodPatch.builder()
                .targetClass("net/minecraft/world/entity/LivingEntity")
                .targetMethod("playBlockFallSound")
                .targetInjectionPoint("INVOKE", GET_SOUND_TYPE)
                .disable()
                .build(),
            // BuiltInRegistriesMixin#afterFreeze (issue #369): runs at the end of BuiltInRegistries.freeze(), which on NeoForge
            // happens at Bootstrap with the root registry already frozen, so CreateRegistries' new registries can't be added.
            // -> CreateRegistries are queued for NewRegistryEvent and the sorted caches built at common setup (ConnectorCompatMod)
            MethodPatch.builder()
                .targetClass("net/minecraft/core/registries/BuiltInRegistries")
                .targetMethod("freeze")
                .targetInjectionPoint("TAIL", null)
                .disable()
                .build(),
            // HudMixin#renderMainHud: Adapter moves it into NeoForge's no-arg updateContextualBarRenderer(), where its
            // @Local graphics/deltaTracker args don't exist (fails at runtime) -> HudTrainOverlayMixin
            MethodPatch.builder()
                .targetClass("net/minecraft/client/gui/Hud")
                .targetMethod("extractHotbarAndDecorations")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/client/gui/Hud;nextContextualInfoState()Lnet/minecraft/client/gui/Hud$ContextualInfo;")
                .disable()
                .build(),
            // ReloadableServerResourcesMixin#add: works as written via AddServerReloadListenersEventMixin (all Fabric mods)
            // PersistentEntitySectionManagerCallbackMixin#onEnteringSection: implicit @Local long finds 2 candidates on NeoForge
            // (NeoForge adds oldSectionKey) -> EntityEvent.EnteringSection in ConnectorCompatMod
            MethodPatch.builder()
                .targetClass("net/minecraft/world/level/entity/PersistentEntitySectionManager$Callback")
                .targetMethod("onMove")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/world/level/entity/PersistentEntitySectionManager$Callback;updateStatus(Lnet/minecraft/world/level/entity/Visibility;Lnet/minecraft/world/level/entity/Visibility;)V")
                .disable()
                .build(),
            // AbstractBoatMixin / ExperienceOrbMixin / ItemEntityMixin#getSlipperiness: Adapter mirrors these into NeoForge's shared
            // IBlockStateExtension#getFriction, which every entity calls, where the handler casts the entity to its own type
            // (ClassCastException on the first player tick) -> BlockSoundControlMixin#getFriction covers all entities
            MethodPatch.builder()
                .targetClass("net/minecraft/world/entity/vehicle/boat/AbstractBoat")
                .targetMethod("getGroundFriction")
                .targetInjectionPoint("INVOKE", BLOCK_GET_FRICTION)
                .disable()
                .build(),
            MethodPatch.builder()
                .targetClass("net/minecraft/world/entity/ExperienceOrb", "net/minecraft/world/entity/item/ItemEntity")
                .targetMethod("tick")
                .targetInjectionPoint("INVOKE", BLOCK_GET_FRICTION)
                .disable()
                .build(),
            // LeashableMixin#getSlipperiness: moved into the shared getFriction, where its entity may be null
            MethodPatch.builder()
                .targetClass("net/minecraft/world/entity/Leashable")
                .targetMethod("angularFriction")
                .targetInjectionPoint("INVOKE", BLOCK_GET_FRICTION)
                .disable()
                .build(),
            // ItemStackMixin#cacheState + #useOnBlock share a BlockPlaceContext, but Adapter moves them into two different
            // CommonHooks methods, so super glue / symmetry wand placement silently stops -> CommonHooksPlacementMixin
            MethodPatch.builder()
                .targetClass("net/minecraft/world/item/ItemStack")
                .targetMethod("useOn")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/world/item/Item;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;")
                .disable()
                .build(),
            MethodPatch.builder()
                .targetClass("net/minecraft/world/item/ItemStack")
                .targetMethod("useOn")
                .targetInjectionPoint("INVOKE", "Lnet/minecraft/world/InteractionResult$Success;wasItemInteraction()Z")
                .disable()
                .build()
            // GuiRendererMixin#addRenderer: works as written via GuiRendererHookRestorer (all Fabric mods)
        ));
    }

    /**
     * Mixins written against hook points this patch restores (see GuiRendererHookRestorer) stay exactly as the mod wrote them,
     * for every Fabric mod. Adapter can't see the restored calls, rejects them, and leaves them unchanged; this marks those
     * rejections as expected so Connector's safeguard doesn't stop the game.
     */
    @Override
    public void registerJarTransformers(TransformerRegistrar registrar, TransformerContext context) {
        registrar.registerAfter("connector_compat_patch:restored_hook_audit", Set.of(TransformerIds.METHOD_PATCHES),
            new RestoredHookAuditFilter(context.patchEnvironment().auditTrail()));
    }
}
