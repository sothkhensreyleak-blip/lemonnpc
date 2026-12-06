package com.lemon.npc.hook;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Optional;

public class FancyHologramsHook {
    private final JavaPlugin plugin;
    private boolean hooked = false;
    private Object hologramManager;
    private Method getHologramMethod;

    public FancyHologramsHook(JavaPlugin plugin) {
        this.plugin = plugin;
        setup();
    }

    private void setup() {
        Plugin fhPlugin = Bukkit.getPluginManager().getPlugin("FancyHolograms");
        if (fhPlugin == null || !fhPlugin.isEnabled()) {
            return;
        }
        try {
            Class<?> pluginClass = Class.forName("de.oliver.fancyholograms.api.FancyHologramsPlugin");
            Method getInstance = pluginClass.getMethod("get");
            Object fhInstance = getInstance.invoke(null);
            Method getManager = pluginClass.getMethod("getHologramManager");
            this.hologramManager = getManager.invoke(fhInstance);
            this.getHologramMethod = this.hologramManager.getClass().getMethod("getHologram", String.class);
            this.hooked = true;
        } catch (Exception ex) {
            plugin.getLogger().warning("Could not bind FancyHolograms API: " + ex.getMessage());
            this.hooked = false;
        }
    }

    public boolean isHooked() {
        return hooked;
    }

    public void moveHologram(String hologramName, Location targetLoc) {
        if (!hooked || hologramName == null || hologramName.isEmpty() || targetLoc == null) return;
        try {
            Object result = getHologramMethod.invoke(hologramManager, hologramName);
            Object holo = null;
            if (result instanceof Optional<?> opt && opt.isPresent()) {
                holo = opt.get();
            } else if (!(result instanceof Optional<?>)) {
                holo = result;
            }
            if (holo == null) return;

            Method getDataMethod = holo.getClass().getMethod("getData");
            Object data = getDataMethod.invoke(holo);
            Method setLocMethod = data.getClass().getMethod("setLocation", Location.class);
            setLocMethod.invoke(data, targetLoc);

            Method queueUpdateMethod = holo.getClass().getMethod("queueUpdate");
            queueUpdateMethod.invoke(holo);
        } catch (Exception ignored) {
        }
    }
}
