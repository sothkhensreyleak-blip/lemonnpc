package com.lemon.npc.hook;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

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
            plugin.getLogger().warning("FancyNpcs hook unavailable: " + ex.getMessage());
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

    public List<String> getAllNpcNames() {
        List<String> names = new ArrayList<>();
        if (!hooked) return names;
        for (Object npc : getAllNpcs()) {
            String name = getNpcName(npc);
            if (name != null && !name.isBlank()) {
                names.add(name);
            }
        }
        return names;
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
     * Reads NPC scale if FancyNpcs exposes getScale() on NPC or NpcData; defaults to 1.0.
     */
    public double getNpcScale(Object npc) {
        if (npc == null) return 1.0;
        try {
            Method getData = npc.getClass().getMethod("getData");
            Object data = getData.invoke(npc);
            if (data != null) {
                for (String methodName : new String[]{"getScale", "getNpcScale"}) {
                    try {
                        Method m = data.getClass().getMethod(methodName);
                        Object val = m.invoke(data);
                        if (val instanceof Number num) {
                            return Math.max(0.1, num.doubleValue());
                        }
                    } catch (NoSuchMethodException ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            Method m = npc.getClass().getMethod("getScale");
            Object val = m.invoke(npc);
            if (val instanceof Number num) {
                return Math.max(0.1, num.doubleValue());
            }
        } catch (Exception ignored) {
        }
        return 1.0;
    }
}
