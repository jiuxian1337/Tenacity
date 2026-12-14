package dev.tenacity.event.impl.game;

import dev.tenacity.event.api.Event;
import net.minecraft.world.World;

/**
 * WorldEvent is fired when an event involving the world occurs.
 * {@link #world} contains the World this event is occurring in.
 **/
public class WorldEvent implements Event {

    /**
     * The kind of world transition this event represents.
     */
    public enum Type {
        /**
         * Fired when a world is loaded in
         * WorldClient#WorldClient(NetHandlerPlayClient, WorldSettings, int, EnumDifficulty, Profiler),
         * MinecraftServer#loadAllWorlds(String, String, long, WorldType, String),
         * and DimensionManager#initDimension(int).
         **/
        LOAD,
        /**
         * Fired when a world is unloaded in
         * Minecraft#loadWorld(WorldClient, String),
         * MinecraftServer#deleteWorldAndStopServer(),
         * and MinecraftServer#stopServer().
         **/
        UNLOAD
    }

    public final World world;
    private final Type type;

    public WorldEvent(World world, Type type) {
        this.world = world;
        this.type = type;
    }

    public World getWorld() {
        return world;
    }

    public Type getType() {
        return type;
    }

    public boolean isLoad() {
        return type == Type.LOAD;
    }

    public boolean isUnload() {
        return type == Type.UNLOAD;
    }

}
