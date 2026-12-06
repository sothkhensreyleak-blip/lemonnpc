package com.lemon.npc.manager;

import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.model.OrbitRingData;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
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

public class OrbitRingManager implements Listener {
    private final JavaPlugin plugin;
    private final FancyNpcsHook hook;
    private final Map<String, OrbitRingData> rings = new HashMap<>();
    private final File dataFile;

    public OrbitRingManager(JavaPlugin plugin, FancyNpcsHook hook) {
        this.plugin = plugin;
        this.hook = hook;
        this.dataFile = new File(plugin.getDataFolder(), "rings.yml");
        Bukkit.getPluginManager().registerEvents(this, plugin);
        startTickLoop();
    }

    public double getConfigSpeed() {
        return plugin.getConfig().getDouble("orbit-speed", 0.24);
    }

    public float getConfigScale() {
        return (float) plugin.getConfig().getDouble("item-scale", 0.5);
    }

    public double getConfigHeightDrop() {
        return plugin.getConfig().getDouble("npc-height-drop", 0.25);
    }

    public int getMaxRingsPerNpc() {
        return Math.max(1, plugin.getConfig().getInt("max-rings-per-npc", 3));
    }

    public boolean isConfigVindicatorEffect() {
        return plugin.getConfig().getBoolean("vindicator-effect-enabled", true);
    }

    public OrbitRingData createRing(String ringName, Location loc, Material initialItem) {
        String key = ringName.toLowerCase();
        removeRing(ringName);

        OrbitRingData ring = new OrbitRingData(
                ringName,
                loc,
                getConfigSpeed(),
                getConfigScale(),
                getConfigHeightDrop(),
                isConfigVindicatorEffect()
        );
        if (initialItem != null && initialItem.isItem()) {
            ring.setOrbitItem(initialItem);
        }
        rings.put(key, ring);
        ensureDisplays(ring, loc);
        triggerVindicatorGroundEffect(loc, true);
        saveAll();
        return ring;
    }

    public OrbitRingData getRing(String ringName) {
        return rings.get(ringName.toLowerCase());
    }

    public List<OrbitRingData> getAllRings() {
        return new ArrayList<>(rings.values());
    }

    public void removeRing(String ringName) {
        OrbitRingData ring = rings.remove(ringName.toLowerCase());
        if (ring == null) return;
        clearDisplays(ring);
        saveAll();
    }

    public String moveOrAttachRing(String ringName, String targetNpcName, Location fallbackPlayerLoc) {
        OrbitRingData ring = getRing(ringName);
        if (ring == null) {
            return "RING_NOT_FOUND";
        }

        if (targetNpcName != null && !targetNpcName.isBlank() && !targetNpcName.equalsIgnoreCase("here")) {
            int existingCount = 0;
            for (OrbitRingData other : rings.values()) {
                if (other != ring && targetNpcName.equalsIgnoreCase(other.getAttachedNpcName())) {
                    existingCount++;
                }
            }
            int maxAllowed = getMaxRingsPerNpc();
            if (existingCount >= maxAllowed) {
                return "LIMIT_REACHED:" + maxAllowed;
            }

            Optional<Object> npcOpt = hook.findNpc(targetNpcName);
            Location npcLoc = npcOpt.map(hook::getNpcLocation).orElse(fallbackPlayerLoc);
            double npcScale = npcOpt.map(hook::getNpcScale).orElse(1.0);

            ring.setAttachedNpcName(targetNpcName);
            if (npcLoc != null) {
                ring.setFixedLocation(npcLoc);
            }

            float adjustedScale = (float) Math.max(0.05, Math.min(ring.getItemScale(), npcScale * 0.5));
            ring.setItemScale(adjustedScale);
            ring.setHeightDrop(getConfigHeightDrop());
            ring.setHeightOffset((0.65 * npcScale) + (existingCount * 0.55 * npcScale) - ring.getHeightDrop());
            ring.setOrbitRadius(1.25 * npcScale + (existingCount * 0.25));

            ensureDisplays(ring, npcLoc);
            triggerVindicatorGroundEffect(npcLoc, true);
            saveAll();
            return "ATTACHED_NPC";
        } else {
            ring.setAttachedNpcName(null);
            ring.setFixedLocation(fallbackPlayerLoc);
            ring.setHeightOffset(0.85);
            ensureDisplays(ring, fallbackPlayerLoc);
            triggerVindicatorGroundEffect(fallbackPlayerLoc, true);
            saveAll();
            return "MOVED_HERE";
        }
    }

    public void setRingItem(OrbitRingData ring, Material material) {
        ring.setOrbitItem(material);
        Location loc = resolveOrigin(ring);
        rebuildDisplays(ring, loc);
        saveAll();
    }

    public void setScrollScale(OrbitRingData ring, float scale) {
        ring.setItemScale(scale);
        Location loc = resolveOrigin(ring);
        rebuildDisplays(ring, loc);
        saveAll();
    }

    public void adjustSpeed(OrbitRingData ring, double delta) {
        ring.setOrbitSpeed(ring.getOrbitSpeed() + delta);
        saveAll();
    }

    public void setSpeedExact(OrbitRingData ring, double speed) {
        ring.setOrbitSpeed(speed);
        saveAll();
    }

    public void setVindicatorEffect(OrbitRingData ring, boolean enabled) {
        ring.setVindicatorEffectEnabled(enabled);
        if (enabled) {
            triggerVindicatorGroundEffect(resolveOrigin(ring), true);
        }
        saveAll();
    }

    /**
     * Spawns Vindicator-style ground-impact smoke puff and subtle dust ring directly to nearby players
     * so the effect remains visible even if client particle/animation toggles are reduced.
     */
    public void triggerVindicatorGroundEffect(Location center, boolean withSound) {
        if (center == null || center.getWorld() == null) return;
        World world = center.getWorld();
        Location groundLoc = center.clone();
        groundLoc.setY(Math.floor(center.getY()) + 0.08);

        for (Player player : world.getPlayers()) {
            if (player.getLocation().distanceSquared(groundLoc) > 64 * 64) continue;

            // Vindicator landing / ground smoke burst
            player.spawnParticle(Particle.SMOKE, groundLoc, 18, 0.45, 0.08, 0.45, 0.03);
            player.spawnParticle(Particle.CLOUD, groundLoc, 8, 0.35, 0.05, 0.35, 0.02);

            if (withSound) {
                player.playSound(groundLoc, Sound.ENTITY_VINDICATOR_AMBIENT, 0.9f, 1.0f);
                player.playSound(groundLoc, Sound.BLOCK_STONE_LAND, 0.7f, 0.85f);
            }
        }
    }

    public void playMinecraftSound(Location loc, String soundKey, float volume, float pitch) {
        if (loc == null || loc.getWorld() == null) return;
        Sound sound = resolveSound(soundKey);
        if (sound == null) return;
        for (Player player : loc.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(loc) <= 64 * 64) {
                player.playSound(loc, sound, volume, pitch);
            }
        }
    }

    public Sound resolveSound(String nameOrKey) {
        if (nameOrKey == null || nameOrKey.isBlank()) return null;
        String upper = nameOrKey.trim().toUpperCase().replace('.', '_').replace('-', '_');
        for (Sound s : Sound.values()) {
            if (s.name().equalsIgnoreCase(upper) || s.name().endsWith("_" + upper)) {
                return s;
            }
        }
        return null;
    }

    private Location resolveOrigin(OrbitRingData ring) {
        String npcName = ring.getAttachedNpcName();
        if (npcName != null && !npcName.isBlank() && hook.isHooked()) {
            Optional<Object> npcOpt = hook.findNpc(npcName);
            if (npcOpt.isPresent()) {
                Location live = hook.getNpcLocation(npcOpt.get());
                if (live != null) {
                    ring.setFixedLocation(live);
                    return live;
                }
            }
        }
        return ring.getFixedLocation();
    }

    private void ensureDisplays(OrbitRingData ring, Location origin) {
        if (origin == null || origin.getWorld() == null) return;
        Chunk chunk = origin.getChunk();
        if (!chunk.isLoaded()) {
            chunk.load();
        }

        int expected = ring.getRows() * ring.getItemsPerRow();
        boolean needsRebuild = ring.getDisplays().size() != expected;
        if (!needsRebuild) {
            for (ItemDisplay d : ring.getDisplays()) {
                if (d == null || !d.isValid()) {
                    needsRebuild = true;
                    break;
                }
            }
        }
        if (needsRebuild) {
            rebuildDisplays(ring, origin);
        }
    }

    private void rebuildDisplays(OrbitRingData ring, Location origin) {
        clearDisplays(ring);
        if (origin == null || origin.getWorld() == null) return;

        World world = origin.getWorld();
        int total = ring.getRows() * ring.getItemsPerRow();
        float scale = ring.getItemScale();

        for (int i = 0; i < total; i++) {
            ItemDisplay display = world.spawn(origin, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(ring.getOrbitItem()));
                d.setGravity(false);
                d.setBillboard(Display.Billboard.FIXED);
                d.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(0f, 0f, 0f, 1f),
                        new Vector3f(scale, scale, scale),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            });
            ring.getDisplays().add(display);
        }
    }

    private void clearDisplays(OrbitRingData ring) {
        for (ItemDisplay d : ring.getDisplays()) {
            if (d != null && d.isValid()) d.remove();
        }
        ring.getDisplays().clear();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        for (OrbitRingData ring : rings.values()) {
            Location loc = resolveOrigin(ring);
            ensureDisplays(ring, loc);
            if (ring.isVindicatorEffectEnabled()) {
                triggerVindicatorGroundEffect(loc, false);
            }
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk loaded = event.getChunk();
        for (OrbitRingData ring : rings.values()) {
            Location loc = resolveOrigin(ring);
            if (loc != null && loc.getWorld() != null && loc.getWorld().equals(loaded.getWorld())) {
                int cx = loc.getBlockX() >> 4;
                int cz = loc.getBlockZ() >> 4;
                if (Math.abs(cx - loaded.getX()) <= 1 && Math.abs(cz - loaded.getZ()) <= 1) {
                    ensureDisplays(ring, loc);
                }
            }
        }
    }

    private void startTickLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (OrbitRingData ring : rings.values()) {
                    Location origin = resolveOrigin(ring);
                    if (origin == null || origin.getWorld() == null) continue;

                    if (!origin.getWorld().getPlayers().isEmpty()) {
                        Chunk chunk = origin.getChunk();
                        if (!chunk.isLoaded()) {
                            chunk.load();
                        }
                    }

                    ensureDisplays(ring, origin);

                    // Periodic Vindicator ground smoke effect every 30 ticks (1.5s) when enabled
                    if (ring.isVindicatorEffectEnabled()) {
                        int counter = ring.getEffectTickCounter() + 1;
                        if (counter >= 30) {
                            counter = 0;
                            triggerVindicatorGroundEffect(origin, false);
                        }
                        ring.setEffectTickCounter(counter);
                    }

                    int perRow = Math.max(1, ring.getItemsPerRow());
                    List<ItemDisplay> displays = ring.getDisplays();

                    for (int i = 0; i < displays.size(); i++) {
                        ItemDisplay display = displays.get(i);
                        if (display == null || !display.isValid()) {
                            rebuildDisplays(ring, origin);
                            break;
                        }

                        int rowIndex = i / perRow;
                        int slotInRow = i % perRow;

                        double rowAngleOffset = (rowIndex % 2 == 0) ? 0.0 : (Math.PI / perRow);
                        double directionSign = (rowIndex % 2 == 0) ? 1.0 : -1.0;

                        double angle = ring.getCurrentAngle() * directionSign
                                + (2.0 * Math.PI * slotInRow / perRow)
                                + rowAngleOffset;

                        double x = origin.getX() + ring.getOrbitRadius() * Math.cos(angle);
                        double z = origin.getZ() + ring.getOrbitRadius() * Math.sin(angle);

                        double rowBaseY = origin.getY() + ring.getHeightOffset() + (rowIndex * 0.55);
                        double waveOffset = Math.sin(ring.getWavePhase() + (slotInRow * 1.1) + (rowIndex * Math.PI))
                                * ring.getWaveAmplitude();
                        double y = rowBaseY + waveOffset;

                        Location itemLoc = new Location(origin.getWorld(), x, y, z);
                        display.teleport(itemLoc);
                    }

                    ring.setCurrentAngle(ring.getCurrentAngle() + ring.getOrbitSpeed());
                    ring.setWavePhase(ring.getWavePhase() + ring.getWaveSpeed());
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void saveAll() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection root = yaml.createSection("rings");

        for (Map.Entry<String, OrbitRingData> entry : rings.entrySet()) {
            OrbitRingData ring = entry.getValue();
            Location loc = ring.getFixedLocation();
            if (loc == null || loc.getWorld() == null) continue;

            ConfigurationSection sec = root.createSection(entry.getKey());
            sec.set("ringName", ring.getRingName());
            sec.set("attachedNpcName", ring.getAttachedNpcName());
            sec.set("world", loc.getWorld().getName());
            sec.set("x", loc.getX());
            sec.set("y", loc.getY());
            sec.set("z", loc.getZ());
            sec.set("yaw", loc.getYaw());
            sec.set("pitch", loc.getPitch());
            sec.set("heightOffset", ring.getHeightOffset());
            sec.set("heightDrop", ring.getHeightDrop());
            sec.set("vindicatorEffectEnabled", ring.isVindicatorEffectEnabled());
            sec.set("orbitItem", ring.getOrbitItem().name());
            sec.set("rows", ring.getRows());
            sec.set("itemsPerRow", ring.getItemsPerRow());
            sec.set("itemScale", ring.getItemScale());
            sec.set("orbitRadius", ring.getOrbitRadius());
            sec.set("orbitSpeed", ring.getOrbitSpeed());
            sec.set("waveAmplitude", ring.getWaveAmplitude());
            sec.set("waveSpeed", ring.getWaveSpeed());
        }

        try {
            yaml.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to save rings.yml: " + ex.getMessage());
        }
    }

    public void loadAll() {
        if (!dataFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = yaml.getConfigurationSection("rings");
        if (root == null) return;

        for (String key : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(key);
            if (sec == null) continue;

            String name = sec.getString("ringName", key);
            String worldName = sec.getString("world");
            World world = (worldName != null) ? Bukkit.getWorld(worldName) : null;
            Location loc = (world != null)
                    ? new Location(world, sec.getDouble("x"), sec.getDouble("y"), sec.getDouble("z"),
                    (float) sec.getDouble("yaw"), (float) sec.getDouble("pitch"))
                    : null;

            OrbitRingData ring = new OrbitRingData(
                    name,
                    loc,
                    sec.getDouble("orbitSpeed", getConfigSpeed()),
                    (float) sec.getDouble("itemScale", getConfigScale()),
                    sec.getDouble("heightDrop", getConfigHeightDrop()),
                    sec.getBoolean("vindicatorEffectEnabled", isConfigVindicatorEffect())
            );
            ring.setAttachedNpcName(sec.getString("attachedNpcName", null));
            ring.setHeightOffset(sec.getDouble("heightOffset", 0.85));

            Material mat = Material.matchMaterial(sec.getString("orbitItem", "DIAMOND"));
            if (mat != null && mat.isItem()) {
                ring.setOrbitItem(mat);
            }
            ring.setRows(sec.getInt("rows", 2));
            ring.setItemsPerRow(sec.getInt("itemsPerRow", 4));
            ring.setOrbitRadius(sec.getDouble("orbitRadius", 1.35));
            ring.setWaveAmplitude(sec.getDouble("waveAmplitude", 0.38));
            ring.setWaveSpeed(sec.getDouble("waveSpeed", 0.28));

            rings.put(name.toLowerCase(), ring);
            ensureDisplays(ring, resolveOrigin(ring));
        }
    }

    public void shutdown() {
        for (OrbitRingData ring : rings.values()) {
            clearDisplays(ring);
        }
        rings.clear();
    }
}
