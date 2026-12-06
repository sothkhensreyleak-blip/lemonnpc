package com.lemon.npc.manager;

import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.model.CoupledNpcConfig;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class NpcManager implements Listener {
    private final JavaPlugin plugin;
    private final FancyNpcsHook hook;
    private final Map<String, CoupledNpcConfig> coupledNpcs = new HashMap<>();
    private final File dataFile;

    public NpcManager(JavaPlugin plugin, FancyNpcsHook hook) {
        this.plugin = plugin;
        this.hook = hook;
        this.dataFile = new File(plugin.getDataFolder(), "coupled-npcs.yml");
        Bukkit.getPluginManager().registerEvents(this, plugin);
        startTickLoop();
    }

    public boolean attachToFancyNpc(String fancyNpcName) {
        Optional<Object> npcOpt = hook.findNpc(fancyNpcName);
        if (npcOpt.isEmpty()) {
            return false;
        }
        Location loc = hook.getNpcLocation(npcOpt.get());
        String key = fancyNpcName.toLowerCase();

        detachFromFancyNpc(fancyNpcName);
        CoupledNpcConfig cfg = new CoupledNpcConfig(fancyNpcName, loc);
        coupledNpcs.put(key, cfg);
        ensureOrbitDisplays(cfg, loc);
        saveAll();
        return true;
    }

    public void detachFromFancyNpc(String fancyNpcName) {
        CoupledNpcConfig cfg = coupledNpcs.remove(fancyNpcName.toLowerCase());
        if (cfg == null) return;
        clearOrbitDisplays(cfg);
        saveAll();
    }

    public CoupledNpcConfig getCoupled(String fancyNpcName) {
        return coupledNpcs.get(fancyNpcName.toLowerCase());
    }

    public List<CoupledNpcConfig> getAllCoupled() {
        return new ArrayList<>(coupledNpcs.values());
    }

    public void setActionCommand(CoupledNpcConfig cfg, String commandLine) {
        cfg.setActionCommand(commandLine);
        saveAll();
    }

    public void runActionForPlayer(CoupledNpcConfig cfg, Player player) {
        if (cfg == null || player == null) return;
        Optional<Object> npcOpt = hook.findNpc(cfg.getFancyNpcName());
        npcOpt.ifPresent(npc -> hook.triggerNpcActions(npc, player));

        String rawCmd = cfg.getActionCommand();
        if (rawCmd != null && !rawCmd.isBlank()) {
            String cmd = rawCmd.trim();
            if (cmd.startsWith("/")) {
                cmd = cmd.substring(1);
            }
            cmd = cmd.replace("%player%", player.getName());
            Bukkit.dispatchCommand(player, cmd);
        }
    }

    public void setOrbitItem(CoupledNpcConfig cfg, Material material) {
        cfg.setOrbitItem(material);
        Location loc = resolveCurrentLocation(cfg);
        rebuildOrbitDisplays(cfg, loc);
        saveAll();
    }

    public void adjustOrbitSpeed(CoupledNpcConfig cfg, double delta) {
        cfg.setOrbitSpeed(cfg.getOrbitSpeed() + delta);
        saveAll();
    }

    public void setOrbitSpeedExact(CoupledNpcConfig cfg, double speed) {
        cfg.setOrbitSpeed(speed);
        saveAll();
    }

    private Location resolveCurrentLocation(CoupledNpcConfig cfg) {
        Optional<Object> npcOpt = hook.findNpc(cfg.getFancyNpcName());
        if (npcOpt.isPresent()) {
            Location live = hook.getNpcLocation(npcOpt.get());
            if (live != null) {
                cfg.setLastKnownLocation(live);
                return live;
            }
        }
        return cfg.getLastKnownLocation();
    }

    private void ensureOrbitDisplays(CoupledNpcConfig cfg, Location origin) {
        if (origin == null || origin.getWorld() == null) return;
        Chunk chunk = origin.getChunk();
        if (!chunk.isLoaded()) {
            chunk.load();
        }

        int expected = cfg.getRows() * cfg.getItemsPerRow();
        boolean needsRebuild = cfg.getOrbitDisplays().size() != expected;
        if (!needsRebuild) {
            for (ItemDisplay d : cfg.getOrbitDisplays()) {
                if (d == null || !d.isValid()) {
                    needsRebuild = true;
                    break;
                }
            }
        }
        if (needsRebuild) {
            rebuildOrbitDisplays(cfg, origin);
        }
    }

    private void rebuildOrbitDisplays(CoupledNpcConfig cfg, Location origin) {
        clearOrbitDisplays(cfg);
        if (origin == null || origin.getWorld() == null) return;

        World world = origin.getWorld();
        int total = cfg.getRows() * cfg.getItemsPerRow();
        float scale = cfg.getItemScale();

        for (int i = 0; i < total; i++) {
            ItemDisplay display = world.spawn(origin, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(cfg.getOrbitItem()));
                d.setGravity(false);
                d.setBillboard(Display.Billboard.FIXED);
                d.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(0f, 0f, 0f, 1f),
                        new Vector3f(scale, scale, scale),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            });
            cfg.getOrbitDisplays().add(display);
        }
    }

    private void clearOrbitDisplays(CoupledNpcConfig cfg) {
        for (ItemDisplay d : cfg.getOrbitDisplays()) {
            if (d != null && d.isValid()) d.remove();
        }
        cfg.getOrbitDisplays().clear();
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Location clickedLoc = event.getRightClicked().getLocation();
        for (CoupledNpcConfig cfg : coupledNpcs.values()) {
            Location npcLoc = resolveCurrentLocation(cfg);
            if (npcLoc != null && npcLoc.getWorld() != null && npcLoc.getWorld().equals(clickedLoc.getWorld())) {
                if (npcLoc.distanceSquared(clickedLoc) <= 2.25) {
                    runActionForPlayer(cfg, event.getPlayer());
                    break;
                }
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        for (CoupledNpcConfig cfg : coupledNpcs.values()) {
            Location loc = resolveCurrentLocation(cfg);
            ensureOrbitDisplays(cfg, loc);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk loaded = event.getChunk();
        for (CoupledNpcConfig cfg : coupledNpcs.values()) {
            Location loc = resolveCurrentLocation(cfg);
            if (loc != null && loc.getWorld() != null && loc.getWorld().equals(loaded.getWorld())) {
                int cx = loc.getBlockX() >> 4;
                int cz = loc.getBlockZ() >> 4;
                if (Math.abs(cx - loaded.getX()) <= 1 && Math.abs(cz - loaded.getZ()) <= 1) {
                    ensureOrbitDisplays(cfg, loc);
                }
            }
        }
    }

    private void startTickLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (CoupledNpcConfig cfg : coupledNpcs.values()) {
                    Optional<Object> npcOpt = hook.findNpc(cfg.getFancyNpcName());
                    Location currentLoc = npcOpt.map(hook::getNpcLocation).orElse(cfg.getLastKnownLocation());
                    if (currentLoc == null || currentLoc.getWorld() == null) continue;

                    if (!currentLoc.getWorld().getPlayers().isEmpty()) {
                        Chunk chunk = currentLoc.getChunk();
                        if (!chunk.isLoaded()) {
                            chunk.load();
                        }
                    }

                    cfg.setLastKnownLocation(currentLoc);
                    ensureOrbitDisplays(cfg, currentLoc);

                    int perRow = Math.max(1, cfg.getItemsPerRow());
                    List<ItemDisplay> displays = cfg.getOrbitDisplays();

                    for (int i = 0; i < displays.size(); i++) {
                        ItemDisplay display = displays.get(i);
                        if (display == null || !display.isValid()) {
                            rebuildOrbitDisplays(cfg, currentLoc);
                            break;
                        }

                        int rowIndex = i / perRow;
                        int slotInRow = i % perRow;

                        double rowAngleOffset = (rowIndex % 2 == 0) ? 0.0 : (Math.PI / perRow);
                        double directionSign = (rowIndex % 2 == 0) ? 1.0 : -1.0;

                        double angle = cfg.getCurrentAngle() * directionSign
                                + (2.0 * Math.PI * slotInRow / perRow)
                                + rowAngleOffset;

                        double x = currentLoc.getX() + cfg.getOrbitRadius() * Math.cos(angle);
                        double z = currentLoc.getZ() + cfg.getOrbitRadius() * Math.sin(angle);

                        double rowBaseY = currentLoc.getY() + 0.85 + (rowIndex * 0.75);
                        double waveOffset = Math.sin(cfg.getWavePhase() + (slotInRow * 1.1) + (rowIndex * Math.PI))
                                * cfg.getWaveAmplitude();
                        double y = rowBaseY + waveOffset;

                        Location itemLoc = new Location(currentLoc.getWorld(), x, y, z);
                        display.teleport(itemLoc);
                    }

                    cfg.setCurrentAngle(cfg.getCurrentAngle() + cfg.getOrbitSpeed());
                    cfg.setWavePhase(cfg.getWavePhase() + cfg.getWaveSpeed());
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void saveAll() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection root = yaml.createSection("coupled");

        for (Map.Entry<String, CoupledNpcConfig> entry : coupledNpcs.entrySet()) {
            CoupledNpcConfig cfg = entry.getValue();
            Location loc = cfg.getLastKnownLocation();
            if (loc == null || loc.getWorld() == null) continue;

            ConfigurationSection sec = root.createSection(entry.getKey());
            sec.set("fancyNpcName", cfg.getFancyNpcName());
            sec.set("world", loc.getWorld().getName());
            sec.set("x", loc.getX());
            sec.set("y", loc.getY());
            sec.set("z", loc.getZ());
            sec.set("yaw", loc.getYaw());
            sec.set("pitch", loc.getPitch());
            sec.set("actionCommand", cfg.getActionCommand());
            sec.set("orbitItem", cfg.getOrbitItem().name());
            sec.set("rows", cfg.getRows());
            sec.set("itemsPerRow", cfg.getItemsPerRow());
            sec.set("itemScale", cfg.getItemScale());
            sec.set("orbitRadius", cfg.getOrbitRadius());
            sec.set("orbitSpeed", cfg.getOrbitSpeed());
            sec.set("waveAmplitude", cfg.getWaveAmplitude());
            sec.set("waveSpeed", cfg.getWaveSpeed());
        }

        try {
            yaml.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to save coupled-npcs.yml: " + ex.getMessage());
        }
    }

    public void loadAll() {
        if (!dataFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = yaml.getConfigurationSection("coupled");
        if (root == null) return;

        for (String key : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(key);
            if (sec == null) continue;

            String name = sec.getString("fancyNpcName", key);
            String worldName = sec.getString("world");
            World world = (worldName != null) ? Bukkit.getWorld(worldName) : null;
            Location fallbackLoc = (world != null)
                    ? new Location(world, sec.getDouble("x"), sec.getDouble("y"), sec.getDouble("z"),
                    (float) sec.getDouble("yaw"), (float) sec.getDouble("pitch"))
                    : null;

            CoupledNpcConfig cfg = new CoupledNpcConfig(name, fallbackLoc);
            cfg.setActionCommand(sec.getString("actionCommand", ""));
            Material mat = Material.matchMaterial(sec.getString("orbitItem", "DIAMOND"));
            if (mat != null && mat.isItem()) {
                cfg.setOrbitItem(mat);
            }
            cfg.setRows(sec.getInt("rows", 2));
            cfg.setItemsPerRow(sec.getInt("itemsPerRow", 4));
            cfg.setItemScale((float) sec.getDouble("itemScale", 0.5));
            cfg.setOrbitRadius(sec.getDouble("orbitRadius", 1.35));
            cfg.setOrbitSpeed(sec.getDouble("orbitSpeed", 0.24));
            cfg.setWaveAmplitude(sec.getDouble("waveAmplitude", 0.38));
            cfg.setWaveSpeed(sec.getDouble("waveSpeed", 0.28));

            coupledNpcs.put(name.toLowerCase(), cfg);
            Location resolved = resolveCurrentLocation(cfg);
            ensureOrbitDisplays(cfg, resolved);
        }
    }

    public void shutdown() {
        for (CoupledNpcConfig cfg : coupledNpcs.values()) {
            clearOrbitDisplays(cfg);
        }
        coupledNpcs.clear();
    }
}
