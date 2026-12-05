package com.lemon.npc;

import com.lemon.npc.command.LemonNpcCommand;
import com.lemon.npc.manager.NpcManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LemonNPCPlugin extends JavaPlugin {
    private NpcManager npcManager;

    @Override
    public void onEnable() {
        this.npcManager = new NpcManager(this);
        if (getCommand("lemonnpc") != null) {
            getCommand("lemonnpc").setExecutor(new LemonNpcCommand(npcManager));
        }
        getLogger().info("LemonNPC enabled!");
    }

    @Override
    public void onDisable() {
        if (npcManager != null) {
            npcManager.shutdown();
        }
        getLogger().info("LemonNPC disabled!");
    }
}
