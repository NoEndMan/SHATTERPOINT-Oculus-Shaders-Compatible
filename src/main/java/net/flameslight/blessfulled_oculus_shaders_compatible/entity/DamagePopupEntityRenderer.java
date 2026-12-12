package net.flameslight.blessfulled_oculus_shaders_compatible.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.flameslight.blessfulled_oculus_shaders_compatible.compat.OculusCompat;
import net.flameslight.blessfulled_oculus_shaders_compatible.mixins.DamagePopupParticleAccessor;
import net.flameslight.blessfulled_oculus_shaders_compatible.mixins.ParticleAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.celestialworkshop.shatterpoint.client.popup.DamagePopupParticle;
import org.celestialworkshop.shatterpoint.misc.RenderUtil;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Draws a wrapped Shatterpoint damage popup the same way the particle did (same position, animation, colors, outline and config),
 * but through the entity PoseStack and buffer source, which shader packs render correctly.
 */
public class DamagePopupEntityRenderer extends EntityRenderer<DamagePopupEntity> {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int MAX_LIGHT = 15;

    /**
     * Builds the renderer.
     *
     * @param context the renderer provider context
     */
    public DamagePopupEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0F;
    }

    /**
     * Renders at any distance, like the particle, but never in the shadow pass: popups cast no shadow.
     *
     * @param entity  the popup entity
     * @param frustum the camera frustum
     * @param camX    the camera x
     * @param camY    the camera y
     * @param camZ    the camera z
     * @return true outside the shadow pass
     */
    @Override
    public boolean shouldRender(DamagePopupEntity entity, @NotNull Frustum frustum, double camX, double camY, double camZ) {
        return !OculusCompat.isRenderingShadowPass();
    }

    /**
     * Draws the damage number and the word like Shatterpoint's particle, from the entity's render cache.
     *
     * @param entity      the popup entity
     * @param entityYaw   the entity yaw, unused
     * @param partialTick the partial tick
     * @param poseStack   the pose stack, at the entity's position
     * @param buffer      the buffer source
     * @param packedLight the entity light, unused: popups are full bright
     */
    @Override
    public void render(DamagePopupEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        /*
            The game starts drawing a particle on the client tick after it was created, and stops on the tick it expires. The
            entity exists slightly before and after that, where the size animation would jump, so nothing is drawn then.
         */
        if (entity.tickCount == 0) {
            return;
        }

        DamagePopupParticle particle = entity.getParticle();

        if (particle == null || !particle.isAlive()) {
            return;
        }

        ParticleAccessor fields = (ParticleAccessor) particle;
        float size = 200F * ((DamagePopupParticleAccessor) particle).blessfulledShaderCombability$getQuadSize();
        float scale = entity.getHalfScale() * RenderUtil.easeOut(fields.blessfulledShaderCombability$getAge() + partialTick, 0F, 0.001F,
                particle.getLifetime(), size);

        /*
            The entity moves before the particle in a client tick, so it lags one tick behind. Offset to the particle's own
            interpolated position, so the popup is drawn exactly where the particle would have drawn it.
         */
        double offsetX = Mth.lerp(partialTick,
                fields.blessfulledShaderCombability$getXo() - entity.xo,
                fields.blessfulledShaderCombability$getX() - entity.getX());
        double offsetY = Mth.lerp(partialTick,
                fields.blessfulledShaderCombability$getYo() - entity.yo,
                fields.blessfulledShaderCombability$getY() - entity.getY());
        double offsetZ = Mth.lerp(partialTick,
                fields.blessfulledShaderCombability$getZo() - entity.zo,
                fields.blessfulledShaderCombability$getZ() - entity.getZ());

        // A copy of the pose: text needs no normals, so this is cheaper than pushing and transforming the pose stack.
        Matrix4f matrix = new Matrix4f(poseStack.last().pose())
                .translate((float) offsetX, (float) offsetY, (float) offsetZ)
                .rotate(entityRenderDispatcher.cameraOrientation())
                .scale(-scale, -scale, scale);

        Font font = getFont();
        font.drawInBatch8xOutline(entity.getDamageNumberText(),
                entity.getDamageNumberX(),
                0F,
                entity.getDamageNumberColor(),
                BLACK,
                matrix,
                buffer,
                LightTexture.FULL_BRIGHT);

        FormattedCharSequence word = entity.getWordText();

        if (word != null) {
            matrix.scale(DamagePopupEntity.WORD_SCALE);
            font.drawInBatch8xOutline(word, entity.getWordX(), entity.getWordY(), WHITE, BLACK, matrix, buffer, LightTexture.FULL_BRIGHT);
        }
    }

    /**
     * Full bright, which skips the block light lookup the game does for every entity each frame.
     *
     * @param entity the popup entity
     * @param pos    the light position
     * @return the maximum light
     */
    @Override
    protected int getBlockLightLevel(DamagePopupEntity entity, BlockPos pos) {
        return MAX_LIGHT;
    }

    /**
     * Full bright, which skips the sky light lookup the game does for every entity each frame.
     *
     * @param entity the popup entity
     * @param pos    the light position
     * @return the maximum light
     */
    @Override
    protected int getSkyLightLevel(DamagePopupEntity entity, BlockPos pos) {
        return MAX_LIGHT;
    }

    /**
     * Required by EntityRenderer, unused.
     *
     * @param entity the popup entity
     * @return the block atlas
     */
    @Override
    public ResourceLocation getTextureLocation(DamagePopupEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
