package com.lemon.npc;

import com.lemon.npc.command.LemonNpcCommand;
import com.lemon.npc.hook.FancyHologramsHook;
import com.lemon.npc.manager.NpcManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LemonNPCPlugin extends JavaPlugin {
    private NpcManager npcManager;
    private FancyHologramsHook hologramsHook;

    @Override
    public void onEnable() {
        this.hologramsHook = new FancyHologramsHook(this);
        this.npcManager = new NpcManager(this, hologramsHook);
        this.npcManager.loadAll();

        if (getCommand("npc") != null) {
            getCommand("npc").setExecutor(new LemonNpcCommand(npcManager));
        }

        if (hologramsHook.isHooked()) {
            getLogger().info("Hooked into FancyHolograms successfully!");
        }
        getLogger().info("LemonNPC enabled!");
    }

    @Override
    public void onDisable() {
        if (npcManager != null) {
            npcManager.saveAll();
            npcManager.shutdown();
        }
        getLogger().info("LemonNPC disabled!");
    }
}
