package net.flameslight.blessfulled_oculus_shaders_compatible.entity;

import net.flameslight.blessfulled_oculus_shaders_compatible.handlers.PopupTrackingHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.celestialworkshop.shatterpoint.Shatterpoint;
import org.celestialworkshop.shatterpoint.client.popup.DamagePopupParticle;
import org.celestialworkshop.shatterpoint.config.SPClientConfig;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Client side only entity that wraps one Shatterpoint damage popup particle, so the popup is drawn through the entity render path.
 * <p>
 * Holds a direct reference to its particle and a render cache built once at spawn: the particle's damage, word and color are
 * final, and a popup lives for less than a second, so the texts, their positions and Shatterpoint's scale and font settings are
 * never read again per frame. A changed setting applies from the next popup.
 */
public class DamagePopupEntity extends Entity {
    /** Size of the word relative to the damage number, same as Shatterpoint's. */
    public static final float WORD_SCALE = 0.65F;

    // Same format as Shatterpoint's. Not thread safe, but popups are only built on the client thread.
    private static final DecimalFormat DAMAGE_NUMBER_FORMAT = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private static final Style SHATTERPOINT_FONT = Style.EMPTY.withFont(Shatterpoint.id("minecraft_ten"));

    // One text line above the damage number. Shatterpoint's own font is drawn 4 damage number pixels higher, converted here to word pixels.
    private static final float WORD_Y = -9F;
    private static final float WORD_Y_SHATTERPOINT_FONT = WORD_Y - 4F / WORD_SCALE;

    @Nullable
    private DamagePopupParticle particle;
    private float halfScale;

    private FormattedCharSequence damageNumberText = FormattedCharSequence.EMPTY;
    private float damageNumberX;
    private int damageNumberColor;

    @Nullable
    private FormattedCharSequence wordText;
    private float wordX;
    private float wordY;

    /**
     * Builds an empty popup entity. Without a particle it discards itself on its first tick.
     *
     * @param type  the entity type
     * @param level the level
     */
    public DamagePopupEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvisible(true);
        setSilent(true);
    }

    /**
     * Sets the wrapped particle and builds the render cache.
     *
     * @param particle          the wrapped particle
     * @param damage            the popup damage
     * @param damageNumberColor the damage number color as ARGB
     * @param word              the popup word, null if its damage type has none
     * @param font              the font used to measure the texts
     */
    public void wrap(DamagePopupParticle particle, float damage, int damageNumberColor, @Nullable String word, Font font) {
        this.particle = particle;
        this.damageNumberColor = damageNumberColor;
        halfScale = SPClientConfig.POPUP_SCALE.get().floatValue() * 0.5F;

        boolean useDefaultFont = SPClientConfig.USE_DEFAULT_FONT.get();
        Style style = useDefaultFont ? Style.EMPTY : SHATTERPOINT_FONT;

        damageNumberText = Component.literal(DAMAGE_NUMBER_FORMAT.format(damage)).setStyle(style).getVisualOrderText();
        damageNumberX = font.width(damageNumberText) * -0.5F;

        if (word != null) {
            wordText = Component.literal(word).setStyle(style).getVisualOrderText();
            wordX = font.width(wordText) * -0.5F;
            wordY = useDefaultFont ? WORD_Y : WORD_Y_SHATTERPOINT_FONT;
        }
    }

    /**
     * Gets the wrapped particle.
     *
     * @return the particle, null if none was set
     */
    @Nullable
    public DamagePopupParticle getParticle() {
        return particle;
    }

    /**
     * Gets half of Shatterpoint's popup scale setting, the factor its size animation is multiplied by.
     *
     * @return half the popup scale
     */
    public float getHalfScale() {
        return halfScale;
    }

    /**
     * Gets the cached damage number text.
     *
     * @return the damage number text
     */
    public FormattedCharSequence getDamageNumberText() {
        return damageNumberText;
    }

    /**
     * Gets the x that centers the damage number.
     *
     * @return the x in damage number pixels
     */
    public float getDamageNumberX() {
        return damageNumberX;
    }

    /**
     * Gets the damage number color.
     *
     * @return the color as ARGB
     */
    public int getDamageNumberColor() {
        return damageNumberColor;
    }

    /**
     * Gets the cached word text.
     *
     * @return the word text, null if the popup has no word
     */
    @Nullable
    public FormattedCharSequence getWordText() {
        return wordText;
    }

    /**
     * Gets the x that centers the word.
     *
     * @return the x in word pixels
     */
    public float getWordX() {
        return wordX;
    }

    /**
     * Gets the y that puts the word above the damage number.
     *
     * @return the y in word pixels
     */
    public float getWordY() {
        return wordY;
    }

    /**
     * Follows the particle or despawns, see PopupTrackingHandler. Skips Entity's base tick: no fire, fluid, portal or block checks.
     */
    @Override
    public void tick() {
        PopupTrackingHandler.tickPopup(this);
    }

    /**
     * Removes the entity and updates the live popup count once.
     *
     * @param reason the removal reason
     */
    @Override
    public void remove(RemovalReason reason) {
        boolean wasRemoved = isRemoved();
        super.remove(reason);
        if (!wasRemoved) {
            PopupTrackingHandler.onDiscarded();
        }
    }

    /**
     * Always renders regardless of distance, like the particle.
     *
     * @param distance the squared distance to the camera
     * @return true
     */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    /**
     * Never targeted by the crosshair.
     *
     * @return false
     */
    @Override
    public boolean isPickable() {
        return false;
    }

    /**
     * Never pushed by other entities.
     *
     * @return false
     */
    @Override
    public boolean isPushable() {
        return false;
    }

    /**
     * Never collides.
     *
     * @return false
     */
    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    /**
     * Never attacked.
     *
     * @return false
     */
    @Override
    public boolean isAttackable() {
        return false;
    }

    /**
     * Never saved.
     *
     * @return false
     */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /**
     * No synched data: the entity never reaches the server and reads no locked data.
     */
    @Override
    protected void defineSynchedData() {
    }

    /**
     * Nothing to load.
     *
     * @param tag the save tag
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    /**
     * Nothing to save.
     *
     * @param tag the save tag
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    /**
     * Required by Entity, never used: this entity only exists on the client.
     *
     * @return a standard add entity packet
     */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
