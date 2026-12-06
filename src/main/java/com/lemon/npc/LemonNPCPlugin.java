package com.lemon.npc;

import com.lemon.npc.command.LemonNpcCommand;
import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.manager.OrbitRingManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class LemonNPCPlugin extends JavaPlugin {
    private FancyNpcsHook fancyNpcsHook;
    private OrbitRingManager ringManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.fancyNpcsHook = new FancyNpcsHook(this);
        this.ringManager = new OrbitRingManager(this, fancyNpcsHook);
        this.ringManager.loadAll();

        PluginCommand cmd = getCommand("lemonnpc");
        if (cmd != null) {
            LemonNpcCommand executor = new LemonNpcCommand(ringManager, fancyNpcsHook);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        getLogger().info("LemonNPC v6.0.0 enabled!");
    }

    @Override
    public void onDisable() {
        if (ringManager != null) {
            ringManager.saveAll();
            ringManager.shutdown();
        }
        getLogger().info("LemonNPC disabled!");
    }
}
