package net.flameslight.blessfulled_oculus_shaders_compatible.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/**
 * The mod's client config (config/shatterpoint_oculus_shaders_compatible-client.toml). Its only option is isDebugMod.
 */
public class ClientConfig {
    /** Name of the generated config file, inside the config folder. */
    public static final String FILE_NAME = "shatterpoint_oculus_shaders_compatible-client.toml";

    /** Default of isDebugMod. */
    public static final boolean DEFAULT_DEBUG_MOD = false;

    /** The registered client config spec. */
    public static final ForgeConfigSpec CLIENT_SPEC;
    /** isDebugMod option. */
    public static final ForgeConfigSpec.BooleanValue DEBUG_MOD;

    private static volatile boolean isDebugMod = DEFAULT_DEBUG_MOD;
    private static volatile boolean isDebugModResolved = false;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Blessfulled Shader Combability client configuration.").push("general");

        DEBUG_MOD = builder
                .comment("Enables this mod's own [DEBUG] log lines.")
                .define("isDebugMod", DEFAULT_DEBUG_MOD);

        builder.pop();
        CLIENT_SPEC = builder.build();
    }

    /**
     * Drops the cached option value, so the next read takes it from the config again. Called on config load and reload.
     */
    public static void refresh() {
        isDebugModResolved = false;
    }

    /**
     * Reads isDebugMod.
     * <p>
     * Safe at any point in the lifecycle: returns the default until the config file has actually
     * been loaded, rather than throwing the way ConfigValue.get() does.
     *
     * @return the option's value, the default until the config file has loaded
     */
    public static boolean isDebugMod() {
        if (!isDebugModResolved) {
            if (!CLIENT_SPEC.isLoaded()) {
                return DEFAULT_DEBUG_MOD;
            }
            isDebugMod = DEBUG_MOD.get();
            isDebugModResolved = true;
        }

        return isDebugMod;
    }

    /**
     * Refreshes the client config cache when this mod's config loads or reloads.
     *
     * @param config    the config of the event
     * @param unloading true if the config is unloading
     */
    public static void onConfigLoaded(ModConfig config, boolean unloading) {
        if (unloading || config.getSpec() != ClientConfig.CLIENT_SPEC) {
            return;
        }
        ClientConfig.refresh();
    }
}
