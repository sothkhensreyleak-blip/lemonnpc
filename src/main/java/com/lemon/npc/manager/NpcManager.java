package com.lemon.npc.manager;

import com.lemon.npc.hook.FancyHologramsHook;
import com.lemon.npc.model.LemonNpcData;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NpcManager implements Listener {
    private final JavaPlugin plugin;
    private final FancyHologramsHook hologramsHook;
    private final Map<String, LemonNpcData> npcs = new HashMap<>();
    private final File dataFile;

    public NpcManager(JavaPlugin plugin, FancyHologramsHook hologramsHook) {
        this.plugin = plugin;
        this.hologramsHook = hologramsHook;
        this.dataFile = new File(plugin.getDataFolder(), "npcs.yml");
        Bukkit.getPluginManager().registerEvents(this, plugin);
        startTickLoop();
    }

    public LemonNpcData createNpc(String id, Location loc) {
        removeNpc(id);
        LemonNpcData data = new LemonNpcData(id, loc);
        ensureNpcSpawned(data);
        npcs.put(id.toLowerCase(), data);
        saveAll();
        return data;
    }

    public LemonNpcData getNpc(String id) {
        return npcs.get(id.toLowerCase());
    }

    public void removeNpc(String id) {
        LemonNpcData data = npcs.remove(id.toLowerCase());
        if (data == null) return;

        clearOrbitDisplays(data);
        clearSeat(data);
        if (data.getNpcEntity() != null && data.getNpcEntity().isValid()) {
            data.getNpcEntity().remove();
        }
        saveAll();
    }

    public void setSkinType(LemonNpcData data, String skinType) {
        String normalized = skinType.toUpperCase();
        String animBefore = data.getAnimation();
        clearSeat(data);

        Entity oldEntity = data.getNpcEntity();
        Location loc = (oldEntity != null && oldEntity.isValid()) ? oldEntity.getLocation() : data.getBaseLocation();

        if (oldEntity != null && oldEntity.isValid()) {
            oldEntity.remove();
        }

        data.setSkinType(normalized);
        data.setBaseLocation(loc);
        Entity newEntity = spawnNpcBySkinType(loc, data.getId(), normalized);
        data.setNpcEntity(newEntity);
        rebuildOrbitDisplays(data);

        if ("SIT".equals(animBefore)) {
            applySeat(data);
        }
        saveAll();
    }

    private Entity spawnNpcBySkinType(Location loc, String displayName, String skinType) {
        World world = loc.getWorld();
        if (world == null) return null;

        return switch (skinType) {
            case "ZOMBIE" -> world.spawn(loc, Zombie.class, z -> {
                z.setCustomName(displayName);
                z.setCustomNameVisible(true);
                z.setAI(false);
                z.setInvulnerable(true);
                z.setSilent(true);
                if (z.getEquipment() != null) {
                    z.getEquipment().clear();
                }
            });
            case "SKELETON" -> world.spawn(loc, Skeleton.class, s -> {
                s.setCustomName(displayName);
                s.setCustomNameVisible(true);
                s.setAI(false);
                s.setInvulnerable(true);
                s.setSilent(true);
                if (s.getEquipment() != null) {
                    s.getEquipment().clear();
                }
            });
            case "CREEPER" -> world.spawn(loc, Creeper.class, c -> {
                c.setCustomName(displayName);
                c.setCustomNameVisible(true);
                c.setAI(false);
                c.setInvulnerable(true);
                c.setSilent(true);
            });
            case "VILLAGER" -> world.spawn(loc, Villager.class, v -> {
                v.setCustomName(displayName);
                v.setCustomNameVisible(true);
                v.setAI(false);
                v.setInvulnerable(true);
                v.setSilent(true);
            });
            default -> world.spawn(loc, ArmorStand.class, as -> {
                as.setCustomName(displayName);
                as.setCustomNameVisible(true);
                as.setGravity(false);
                as.setInvulnerable(true);
                as.setSilent(true);
                as.setArms(true);
                as.setBasePlate(false);

                EntityEquipment eq = as.getEquipment();
                if (eq != null) {
                    ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                    if (head.getItemMeta() instanceof SkullMeta meta) {
                        meta.setOwner("Steve");
                        head.setItemMeta(meta);
                    }
                    eq.setHelmet(head);
                }
            });
        };
    }

    public void setOrbitItem(LemonNpcData data, Material material) {
        data.setOrbitItem(material);
        rebuildOrbitDisplays(data);
        saveAll();
    }

    public void adjustOrbitSpeed(LemonNpcData data, double delta) {
        data.setOrbitSpeed(data.getOrbitSpeed() + delta);
        saveAll();
    }

    public void setOrbitSpeedExact(LemonNpcData data, double speed) {
        data.setOrbitSpeed(speed);
        saveAll();
    }

    public void setAnimation(LemonNpcData data, String mode) {
        clearSeat(data);
        String upper = mode.toUpperCase();
        data.setAnimation(upper);

        Entity npc = data.getNpcEntity();
        if (npc == null || !npc.isValid()) return;

        Location loc = npc.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        switch (upper) {
            case "SIT" -> applySeat(data);
            case "RUN_PATROL" -> {
                if (data.getPatrolPoints().isEmpty()) {
                    data.getPatrolPoints().add(loc.clone().add(4, 0, 0));
                    data.getPatrolPoints().add(loc.clone().add(4, 0, 4));
                    data.getPatrolPoints().add(loc.clone().add(0, 0, 4));
                    data.getPatrolPoints().add(loc.clone());
                }
            }
            default -> data.setAnimation("NONE");
        }
        saveAll();
    }

    private void applySeat(LemonNpcData data) {
        Entity npc = data.getNpcEntity();
        if (npc == null || !npc.isValid()) return;
        Location loc = npc.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        ArmorStand seat = world.spawn(loc.clone().subtract(0, 0.55, 0), ArmorStand.class, as -> {
            as.setVisible(false);
            as.setGravity(false);
            as.setMarker(true);
            as.setSmall(true);
        });
        seat.addPassenger(npc);
        data.setSeatEntity(seat);
    }

    private void ensureNpcSpawned(LemonNpcData data) {
        Location loc = data.getBaseLocation();
        if (loc == null || loc.getWorld() == null) return;

        Chunk chunk = loc.getChunk();
        if (!chunk.isLoaded()) {
            chunk.load();
        }

        Entity npc = data.getNpcEntity();
        if (npc == null || !npc.isValid()) {
            Entity spawned = spawnNpcBySkinType(loc, data.getId(), data.getSkinType());
            data.setNpcEntity(spawned);
            if ("SIT".equals(data.getAnimation())) {
                applySeat(data);
            }
        }

        int expectedTotal = data.getRows() * data.getItemsPerRow();
        boolean needsRebuild = data.getOrbitDisplays().size() != expectedTotal;
        if (!needsRebuild) {
            for (ItemDisplay d : data.getOrbitDisplays()) {
                if (d == null || !d.isValid()) {
                    needsRebuild = true;
                    break;
                }
            }
        }

        if (needsRebuild) {
            rebuildOrbitDisplays(data);
        }
    }

    private void rebuildOrbitDisplays(LemonNpcData data) {
        clearOrbitDisplays(data);
        Entity npc = data.getNpcEntity();
        Location origin = (npc != null && npc.isValid()) ? npc.getLocation() : data.getBaseLocation();
        if (origin == null || origin.getWorld() == null) return;

        World world = origin.getWorld();
        int total = data.getRows() * data.getItemsPerRow();
        float scale = data.getItemScale();

        for (int i = 0; i < total; i++) {
            ItemDisplay display = world.spawn(origin, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(data.getOrbitItem()));
                d.setGravity(false);
                d.setBillboard(Display.Billboard.FIXED);
                d.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(0f, 0f, 0f, 1f),
                        new Vector3f(scale, scale, scale),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            });
            data.getOrbitDisplays().add(display);
        }
    }

    private void clearOrbitDisplays(LemonNpcData data) {
        for (ItemDisplay d : data.getOrbitDisplays()) {
            if (d != null && d.isValid()) d.remove();
        }
        data.getOrbitDisplays().clear();
    }

    private void clearSeat(LemonNpcData data) {
        Entity seat = data.getSeatEntity();
        if (seat != null && seat.isValid()) {
            seat.eject();
            seat.remove();
        }
        data.setSeatEntity(null);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        for (LemonNpcData data : npcs.values()) {
            ensureNpcSpawned(data);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk loaded = event.getChunk();
        for (LemonNpcData data : npcs.values()) {
            Location loc = data.getBaseLocation();
            if (loc != null && loc.getWorld() != null && loc.getWorld().equals(loaded.getWorld())) {
                int cx = loc.getBlockX() >> 4;
                int cz = loc.getBlockZ() >> 4;
                if (Math.abs(cx - loaded.getX()) <= 1 && Math.abs(cz - loaded.getZ()) <= 1) {
                    ensureNpcSpawned(data);
                }
            }
        }
    }

    private void startTickLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (LemonNpcData data : npcs.values()) {
                    Location baseLoc = data.getBaseLocation();
                    if (baseLoc == null || baseLoc.getWorld() == null) continue;

                    // Keep chunk active around NPC when online players exist in world so it never freezes
                    if (!baseLoc.getWorld().getPlayers().isEmpty()) {
                        Chunk chunk = baseLoc.getChunk();
                        if (!chunk.isLoaded()) {
                            chunk.load();
                        }
                        Entity npc = data.getNpcEntity();
                        if (npc == null || !npc.isValid()) {
                            ensureNpcSpawned(data);
                        }
                    }

                    Entity npc = data.getNpcEntity();
                    if (npc == null || !npc.isValid()) continue;

                    // 1. Continuous patrol running animation
                    if ("RUN_PATROL".equals(data.getAnimation()) && !data.getPatrolPoints().isEmpty()) {
                        Location target = data.getPatrolPoints().get(data.getCurrentPatrolIndex());
                        Location current = npc.getLocation();
                        if (target.getWorld() != null && target.getWorld().equals(current.getWorld())) {
                            Vector dir = target.toVector().subtract(current.toVector());
                            if (dir.length() < 0.35) {
                                int next = (data.getCurrentPatrolIndex() + 1) % data.getPatrolPoints().size();
                                data.setCurrentPatrolIndex(next);
                            } else {
                                dir.normalize().multiply(0.24);
                                Location nextLoc = current.add(dir);
                                nextLoc.setYaw((float) Math.toDegrees(Math.atan2(-dir.getX(), dir.getZ())));
                                npc.teleport(nextLoc);
                            }
                        }
                    }

                    // 2. Fast dual-row wave orbiting items
                    Location base = npc.getLocation();
                    int perRow = Math.max(1, data.getItemsPerRow());
                    List<ItemDisplay> displays = data.getOrbitDisplays();

                    for (int i = 0; i < displays.size(); i++) {
                        ItemDisplay display = displays.get(i);
                        if (display == null || !display.isValid()) {
                            rebuildOrbitDisplays(data);
                            break;
                        }

                        int rowIndex = i / perRow;
                        int slotInRow = i % perRow;

                        double rowAngleOffset = (rowIndex % 2 == 0) ? 0.0 : (Math.PI / perRow);
                        double directionSign = (rowIndex % 2 == 0) ? 1.0 : -1.0;

                        double angle = data.getCurrentAngle() * directionSign
                                + (2.0 * Math.PI * slotInRow / perRow)
                                + rowAngleOffset;

                        double x = base.getX() + data.getOrbitRadius() * Math.cos(angle);
                        double z = base.getZ() + data.getOrbitRadius() * Math.sin(angle);

                        double rowBaseY = base.getY() + 0.85 + (rowIndex * 0.75);
                        double waveOffset = Math.sin(data.getWavePhase() + (slotInRow * 1.1) + (rowIndex * Math.PI))
                                * data.getWaveAmplitude();
                        double y = rowBaseY + waveOffset;

                        Location itemLoc = new Location(base.getWorld(), x, y, z);
                        display.teleport(itemLoc);
                    }

                    // 3. Couple / sync linked FancyHolograms above NPC
                    if (data.getLinkedHologram() != null && hologramsHook.isHooked()) {
                        Location holoLoc = base.clone().add(0, 2.75, 0);
                        hologramsHook.moveHologram(data.getLinkedHologram(), holoLoc);
                    }

                    data.setCurrentAngle(data.getCurrentAngle() + data.getOrbitSpeed());
                    data.setWavePhase(data.getWavePhase() + data.getWaveSpeed());
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void saveAll() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            return;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection root = yaml.createSection("npcs");

        for (Map.Entry<String, LemonNpcData> entry : npcs.entrySet()) {
            LemonNpcData data = entry.getValue();
            Location loc = (data.getNpcEntity() != null && data.getNpcEntity().isValid())
                    ? data.getNpcEntity().getLocation()
                    : data.getBaseLocation();
            if (loc == null || loc.getWorld() == null) continue;

            ConfigurationSection sec = root.createSection(entry.getKey());
            sec.set("id", data.getId());
            sec.set("world", loc.getWorld().getName());
            sec.set("x", loc.getX());
            sec.set("y", loc.getY());
            sec.set("z", loc.getZ());
            sec.set("yaw", loc.getYaw());
            sec.set("pitch", loc.getPitch());
            sec.set("skinType", data.getSkinType());
            sec.set("orbitItem", data.getOrbitItem().name());
            sec.set("rows", data.getRows());
            sec.set("itemsPerRow", data.getItemsPerRow());
            sec.set("itemScale", data.getItemScale());
            sec.set("orbitRadius", data.getOrbitRadius());
            sec.set("orbitSpeed", data.getOrbitSpeed());
            sec.set("waveAmplitude", data.getWaveAmplitude());
            sec.set("waveSpeed", data.getWaveSpeed());
            sec.set("animation", data.getAnimation());
            sec.set("linkedHologram", data.getLinkedHologram());
        }

        try {
            yaml.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to save npcs.yml: " + ex.getMessage());
        }
    }

    public void loadAll() {
        if (!dataFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = yaml.getConfigurationSection("npcs");
        if (root == null) return;

        for (String key : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(key);
            if (sec == null) continue;

            String worldName = sec.getString("world");
            World world = (worldName != null) ? Bukkit.getWorld(worldName) : null;
            if (world == null) continue;

            double x = sec.getDouble("x");
            double y = sec.getDouble("y");
            double z = sec.getDouble("z");
            float yaw = (float) sec.getDouble("yaw");
            float pitch = (float) sec.getDouble("pitch");
            Location loc = new Location(world, x, y, z, yaw, pitch);

            String id = sec.getString("id", key);
            LemonNpcData data = new LemonNpcData(id, loc);
            data.setSkinType(sec.getString("skinType", "STEVE"));

            Material mat = Material.matchMaterial(sec.getString("orbitItem", "DIAMOND"));
            if (mat != null && mat.isItem()) {
                data.setOrbitItem(mat);
            }
            data.setRows(sec.getInt("rows", 2));
            data.setItemsPerRow(sec.getInt("itemsPerRow", 4));
            data.setItemScale((float) sec.getDouble("itemScale", 0.5));
            data.setOrbitRadius(sec.getDouble("orbitRadius", 1.35));
            data.setOrbitSpeed(sec.getDouble("orbitSpeed", 0.22));
            data.setWaveAmplitude(sec.getDouble("waveAmplitude", 0.35));
            data.setWaveSpeed(sec.getDouble("waveSpeed", 0.25));
            data.setAnimation(sec.getString("animation", "NONE"));
            data.setLinkedHologram(sec.getString("linkedHologram", null));

            ensureNpcSpawned(data);
            npcs.put(id.toLowerCase(), data);
        }
    }

    public void shutdown() {
        for (LemonNpcData data : npcs.values()) {
            clearOrbitDisplays(data);
            clearSeat(data);
            if (data.getNpcEntity() != null && data.getNpcEntity().isValid()) {
                data.getNpcEntity().remove();
            }
        }
        npcs.clear();
    }
}
