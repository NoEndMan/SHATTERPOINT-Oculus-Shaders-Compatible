package net.flameslight.blessfulled_oculus_shaders_compatible.mixins;

import org.celestialworkshop.shatterpoint.client.popup.DamagePopupParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads the private size of a Shatterpoint damage popup particle, the only popup value that changes while the popup lives.
 */
@Mixin(DamagePopupParticle.class)
public interface DamagePopupParticleAccessor {
    /**
     * Reads the size, which Shatterpoint updates every tick by the distance to the player.
     *
     * @return the particle's size
     */
    @Accessor(value = "quadSize", remap = false)
    float blessfulledShaderCombability$getQuadSize();
}
