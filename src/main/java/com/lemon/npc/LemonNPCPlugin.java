package com.lemon.npc;

import com.lemon.npc.command.LemonNpcCommand;
import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.manager.NpcManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LemonNPCPlugin extends JavaPlugin {
    private FancyNpcsHook fancyNpcsHook;
    private NpcManager npcManager;

    @Override
    public void onEnable() {
        this.fancyNpcsHook = new FancyNpcsHook(this);
        if (!this.fancyNpcsHook.isHooked()) {
            getLogger().severe("FancyNpcs was not found or failed to hook! Disabling LemonNPC.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.npcManager = new NpcManager(this, fancyNpcsHook);
        this.npcManager.loadAll();

        if (getCommand("lemonnpc") != null) {
            getCommand("lemonnpc").setExecutor(new LemonNpcCommand(npcManager, fancyNpcsHook));
        }

        getLogger().info("LemonNPC hooked into FancyNpcs successfully!");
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
