package fuzs.convenienteffects.common.client.handler;

import fuzs.convenienteffects.common.ConvenientEffects;
import fuzs.convenienteffects.common.config.ClientConfig;
import fuzs.convenienteffects.common.config.ServerConfig;
import fuzs.convenienteffects.common.handler.VanillaEffectsHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.jspecify.annotations.Nullable;

public class VanillaEffectsClientHandler {

    public static void onSetupFog(Camera camera, float partialTick, @Nullable FogEnvironment fogEnvironment, FogType fogType, FogData fogData) {
        onSetupBlindnessFog(camera, fogType, fogData);
        onSetupFireResistanceFog(camera, partialTick, fogType, fogData);
    }

    private static void onSetupBlindnessFog(Camera camera, FogType fogType, FogData fogData) {
        if (!ConvenientEffects.CONFIG.get(ServerConfig.class).strongerBlindness) {
            return;
        }

        if (fogType != FogType.LAVA && fogType != FogType.POWDER_SNOW && camera.entity() instanceof LocalPlayer player
                && player.hasEffect(MobEffects.BLINDNESS)) {
            MobEffectInstance mobEffectInstance = player.getEffect(MobEffects.BLINDNESS);
            float multiplier = VanillaEffectsHandler.getVisibilityMultiplier(mobEffectInstance.getAmplifier());
            fogData.environmentalStart *= multiplier;
            fogData.environmentalEnd *= multiplier;
        }
    }

    /**
     * Values for {@code renderDistanceInChunks} and {@code renderDistanceInBlocks} are copied from
     * {@link net.minecraft.client.renderer.fog.FogRenderer#setupFog(Camera, int, DeltaTracker, float, ClientLevel, boolean)}.
     */
    private static void onSetupFireResistanceFog(Camera camera, float partialTick, FogType fogType, FogData fogData) {
        if (!ConvenientEffects.CONFIG.get(ClientConfig.class).betterFireResistanceVision) {
            return;
        }

        if (fogType == FogType.LAVA && camera.entity() instanceof LocalPlayer player && applyFireResistanceEffects(
                player)) {
            MobEffectInstance mobEffectInstance = player.getEffect(MobEffects.FIRE_RESISTANCE);
            float fogDistance;
            // infinite duration returns -1, so we cannot handle that below
            if (player.isCreative() || mobEffectInstance.isInfiniteDuration()) {
                fogDistance = 1.0F;
            } else {
                float effectFadeTime = ConvenientEffects.CONFIG.get(ClientConfig.class).effectFadeTime * 20.0F;
                fogDistance = Math.clamp((mobEffectInstance.getDuration() - partialTick) / effectFadeTime, 0.0F, 1.0F);
            }

            int renderDistanceInChunks = Minecraft.getInstance().options.getEffectiveRenderDistance();
            float renderDistanceInBlocks = renderDistanceInChunks * 16;
            fogData.environmentalStart = Mth.lerp(fogDistance, 0.25F, -4.0F);
            fogData.environmentalEnd = Mth.lerp(fogDistance, 1.0F, renderDistanceInBlocks * 0.25F);
        }
    }

    private static boolean applyFireResistanceEffects(Player player) {
        // this is already handled in vanilla for spectators
        return player.isCreative() || !player.isSpectator() && player.hasEffect(MobEffects.FIRE_RESISTANCE);
    }
}
