package com.lemon.npc.hook;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;

/**
 * Reflection bridge to FancyNpcs so LemonNPC hooks directly into FancyNpcs NPCs
 * and triggers actions or reads locations across FancyNpcs builds and server versions.
 */
public class FancyNpcsHook {
    private final JavaPlugin plugin;
    private boolean hooked = false;
    private Object npcManager;
    private Method getNpcByNameMethod;
    private Method getAllNpcsMethod;

    public FancyNpcsHook(JavaPlugin plugin) {
        this.plugin = plugin;
        bind();
    }

    private void bind() {
        Plugin fnPlugin = Bukkit.getPluginManager().getPlugin("FancyNpcs");
        if (fnPlugin == null || !fnPlugin.isEnabled()) {
            return;
        }
        try {
            Class<?> pluginClass = Class.forName("de.oliver.fancynpcs.api.FancyNpcsPlugin");
            Method getInstance = pluginClass.getMethod("get");
            Object fnInstance = getInstance.invoke(null);

            Method getManager = pluginClass.getMethod("getNpcManager");
            this.npcManager = getManager.invoke(fnInstance);

            for (String methodName : new String[]{"getNpc", "getNpcByName"}) {
                try {
                    this.getNpcByNameMethod = this.npcManager.getClass().getMethod(methodName, String.class);
                    break;
                } catch (NoSuchMethodException ignored) {
                }
            }

            try {
                this.getAllNpcsMethod = this.npcManager.getClass().getMethod("getAllNpcs");
            } catch (NoSuchMethodException ignored) {
            }

            this.hooked = (this.npcManager != null && this.getNpcByNameMethod != null);
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to hook FancyNpcs: " + ex.getMessage());
            this.hooked = false;
        }
    }

    public boolean isHooked() {
        return hooked;
    }

    public Optional<Object> findNpc(String nameOrId) {
        if (!hooked || nameOrId == null || nameOrId.isBlank()) {
            return Optional.empty();
        }
        try {
            Object raw = getNpcByNameMethod.invoke(npcManager, nameOrId);
            if (raw instanceof Optional<?> opt) {
                return opt.map(o -> o);
            }
            if (raw != null) {
                return Optional.of(raw);
            }
        } catch (Exception ignored) {
        }

        for (Object npc : getAllNpcs()) {
            String npcName = getNpcName(npc);
            String npcId = getNpcId(npc);
            if ((npcName != null && npcName.equalsIgnoreCase(nameOrId))
                    || (npcId != null && npcId.equalsIgnoreCase(nameOrId))) {
                return Optional.of(npc);
            }
        }
        return Optional.empty();
    }

    public Collection<?> getAllNpcs() {
        if (!hooked || getAllNpcsMethod == null) {
            return Collections.emptyList();
        }
        try {
            Object res = getAllNpcsMethod.invoke(npcManager);
            if (res instanceof Collection<?> col) {
                return col;
            }
        } catch (Exception ignored) {
        }
        return Collections.emptyList();
    }

    public String getNpcName(Object npc) {
        if (npc == null) return null;
        for (String methodName : new String[]{"getName", "getDisplayName"}) {
            try {
                Method m = npc.getClass().getMethod(methodName);
                Object val = m.invoke(npc);
                if (val != null) return String.valueOf(val);
            } catch (Exception ignored) {
            }
        }
        try {
            Method getData = npc.getClass().getMethod("getData");
            Object data = getData.invoke(npc);
            if (data != null) {
                Method getName = data.getClass().getMethod("getName");
                Object val = getName.invoke(data);
                if (val != null) return String.valueOf(val);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public String getNpcId(Object npc) {
        if (npc == null) return null;
        try {
            Method m = npc.getClass().getMethod("getId");
            Object val = m.invoke(npc);
            if (val != null) return String.valueOf(val);
        } catch (Exception ignored) {
        }
        try {
            Method getData = npc.getClass().getMethod("getData");
            Object data = getData.invoke(npc);
            if (data != null) {
                Method getId = data.getClass().getMethod("getId");
                Object val = getId.invoke(data);
                if (val != null) return String.valueOf(val);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public Location getNpcLocation(Object npc) {
        if (npc == null) return null;
        try {
            Method getData = npc.getClass().getMethod("getData");
            Object data = getData.invoke(npc);
            if (data != null) {
                Method getLoc = data.getClass().getMethod("getLocation");
                Object val = getLoc.invoke(data);
                if (val instanceof Location loc) {
                    return loc.clone();
                }
            }
        } catch (Exception ignored) {
        }
        try {
            Method getLoc = npc.getClass().getMethod("getLocation");
            Object val = getLoc.invoke(npc);
            if (val instanceof Location loc) {
                return loc.clone();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * Triggers FancyNpcs actions for a player if the underlying FancyNpcs version exposes action execution methods.
     */
    public boolean triggerNpcActions(Object npc, Player player) {
        if (npc == null || player == null) return false;
        for (String methodName : new String[]{"executeActions", "runActions", "interact"}) {
            try {
                for (Method m : npc.getClass().getMethods()) {
                    if (m.getName().equals(methodName) && m.getParameterCount() == 1
                            && m.getParameterTypes()[0].isAssignableFrom(Player.class)) {
                        m.invoke(npc, player);
                        return true;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }
}
