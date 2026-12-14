package dev.tenacity.scripting.api.bindings;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

public class UserBinding {

    public String uid() {
        Session session = getSession();
        return session == null ? "" : String.valueOf(session.getPlayerID());
    }

    public String username() {
        Session session = getSession();
        return session == null ? "" : String.valueOf(session.getUsername());
    }

    public String discordTag() {
        return username();
    }

    private Session getSession() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc == null ? null : mc.getSession();
    }

}
