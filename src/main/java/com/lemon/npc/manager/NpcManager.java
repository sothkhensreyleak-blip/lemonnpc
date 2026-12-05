package com.lemon.npc.manager;

import com.lemon.npc.model.LemonNpcData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NpcManager {
    private final JavaPlugin plugin;
    private final Map<String, LemonNpcData> npcs = new HashMap<>();

    public NpcManager(JavaPlugin plugin) {
        this.plugin = plugin;
        startTickLoop();
    }

    public LemonNpcData createNpc(String id, Location loc) {
        removeNpc(id);
        LemonNpcData data = new LemonNpcData(id, loc);

        World world = loc.getWorld();
        if (world == null) return data;

        Villager npc = world.spawn(loc, Villager.class, v -> {
            v.setCustomName("§eLemonNPC §7- §f" + id);
            v.setCustomNameVisible(true);
            v.setAI(false);
            v.setInvulnerable(true);
            v.setSilent(true);
        });

        data.setNpcEntity(npc);
        rebuildOrbitDisplays(data);
        npcs.put(id.toLowerCase(), data);
        return data;
    }

    public LemonNpcData getNpc(String id) {
        return npcs.get(id.toLowerCase());
    }

    public void removeNpc(String id) {
        LemonNpcData data = npcs.remove(id.toLowerCase());
        if (data == null) return;

        clearOrbitDisplays(data);
        clearMount(data);
        if (data.getNpcEntity() != null && data.getNpcEntity().isValid()) {
            data.getNpcEntity().remove();
        }
    }

    public void setOrbitItem(LemonNpcData data, Material material) {
        data.setOrbitItem(material);
        rebuildOrbitDisplays(data);
    }

    public void adjustOrbitSpeed(LemonNpcData data, double delta) {
        data.setOrbitSpeed(data.getOrbitSpeed() + delta);
    }

    public void setAnimation(LemonNpcData data, String mode) {
        clearMount(data);
        String upper = mode.toUpperCase();
        data.setAnimation(upper);

        Entity npc = data.getNpcEntity();
        if (npc == null || !npc.isValid()) return;

        Location loc = npc.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        switch (upper) {
            case "SIT" -> {
                ArmorStand seat = world.spawn(loc.clone().subtract(0, 0.6, 0), ArmorStand.class, as -> {
                    as.setVisible(false);
                    as.setGravity(false);
                    as.setMarker(true);
                    as.setSmall(true);
                });
                seat.addPassenger(npc);
                data.setMountEntity(seat);
            }
            case "RIDE_WOLF" -> {
                Wolf wolf = world.spawn(loc, Wolf.class, w -> {
                    w.setCustomName("§6" + data.getId() + " Mount");
                    w.setInvulnerable(true);
                });
                wolf.addPassenger(npc);
                data.setMountEntity(wolf);
            }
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
    }

    private void rebuildOrbitDisplays(LemonNpcData data) {
        clearOrbitDisplays(data);
        Entity npc = data.getNpcEntity();
        if (npc == null || !npc.isValid()) return;

        World world = npc.getWorld();
        for (int i = 0; i < data.getOrbitCount(); i++) {
            ItemDisplay display = world.spawn(npc.getLocation(), ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(data.getOrbitItem()));
                d.setGravity(false);
                d.setBillboard(Display.Billboard.FIXED);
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

    private void clearMount(LemonNpcData data) {
        Entity mount = data.getMountEntity();
        if (mount != null && mount.isValid()) {
            mount.eject();
            mount.remove();
        }
        data.setMountEntity(null);
    }

    private void startTickLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (LemonNpcData data : npcs.values()) {
                    Entity npc = data.getNpcEntity();
                    if (npc == null || !npc.isValid()) continue;

                    if ("RUN_PATROL".equals(data.getAnimation()) && !data.getPatrolPoints().isEmpty()) {
                        Location target = data.getPatrolPoints().get(data.getCurrentPatrolIndex());
                        Location current = npc.getLocation();
                        if (target.getWorld() != null && target.getWorld().equals(current.getWorld())) {
                            Vector dir = target.toVector().subtract(current.toVector());
                            if (dir.length() < 0.35) {
                                int next = (data.getCurrentPatrolIndex() + 1) % data.getPatrolPoints().size();
                                data.setCurrentPatrolIndex(next);
                            } else {
                                dir.normalize().multiply(0.22);
                                Location nextLoc = current.add(dir);
                                nextLoc.setYaw((float) Math.toDegrees(Math.atan2(-dir.getX(), dir.getZ())));
                                npc.teleport(nextLoc);
                            }
                        }
                    }

                    Location center = npc.getLocation().add(0, 1.1, 0);
                    double baseAngle = data.getCurrentAngle();
                    List<ItemDisplay> displays = data.getOrbitDisplays();
                    int count = displays.size();

                    for (int i = 0; i < count; i++) {
                        ItemDisplay display = displays.get(i);
                        if (display == null || !display.isValid()) continue;

                        double angle = baseAngle + (2 * Math.PI * i / count);
                        double x = center.getX() + data.getOrbitRadius() * Math.cos(angle);
                        double z = center.getZ() + data.getOrbitRadius() * Math.sin(angle);

                        Location itemLoc = new Location(center.getWorld(), x, center.getY(), z);
                        display.teleport(itemLoc);
                    }

                    data.setCurrentAngle(baseAngle + data.getOrbitSpeed());
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void shutdown() {
        for (String id : new ArrayList<>(npcs.keySet())) {
            removeNpc(id);
        }
    }
}
