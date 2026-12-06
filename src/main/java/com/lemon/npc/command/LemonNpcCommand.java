package com.lemon.npc.command;

import com.lemon.npc.manager.NpcManager;
import com.lemon.npc.model.LemonNpcData;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LemonNpcCommand implements CommandExecutor {
    private final NpcManager npcManager;

    public LemonNpcCommand(NpcManager npcManager) {
        this.npcManager = npcManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        if (args.length < 2) {
            player.sendMessage("§e/npc create <id>");
            player.sendMessage("§e/npc remove <id>");
            player.sendMessage("§e/npc item <id> <MATERIAL>");
            player.sendMessage("§e/npc speed <id> <set|add> <value>");
            player.sendMessage("§e/npc anim <id> <NONE|RUN_PATROL|SIT>");
            player.sendMessage("§e/npc skin <id> <STEVE|ZOMBIE|SKELETON|CREEPER|VILLAGER>");
            player.sendMessage("§e/npc hologram <id> <hologramName|none>");
            return true;
        }

        String sub = args[0].toLowerCase();
        String id = args[1];

        switch (sub) {
            case "create" -> {
                npcManager.createNpc(id, player.getLocation());
                player.sendMessage("§aCreated NPC §f" + id);
            }
            case "remove" -> {
                npcManager.removeNpc(id);
                player.sendMessage("§cRemoved NPC §f" + id);
            }
            case "item" -> {
                if (args.length < 3) return true;
                LemonNpcData npc = npcManager.getNpc(id);
                if (npc == null) {
                    player.sendMessage("§cNPC not found.");
                    return true;
                }
                Material mat = Material.matchMaterial(args[2].toUpperCase());
                if (mat == null || !mat.isItem()) {
                    player.sendMessage("§cInvalid item material.");
                    return true;
                }
                npcManager.setOrbitItem(npc, mat);
                player.sendMessage("§aSet orbit item of §f" + id + " §ato §f" + mat.name());
            }
            case "speed" -> {
                if (args.length < 4) return true;
                LemonNpcData npc = npcManager.getNpc(id);
                if (npc == null) {
                    player.sendMessage("§cNPC not found.");
                    return true;
                }
                try {
                    double val = Double.parseDouble(args[3]);
                    if (args[2].equalsIgnoreCase("set")) {
                        npcManager.setOrbitSpeedExact(npc, val);
                    } else if (args[2].equalsIgnoreCase("add")) {
                        npcManager.adjustOrbitSpeed(npc, val);
                    }
                    player.sendMessage("§aOrbit speed is now §f" + npc.getOrbitSpeed());
                } catch (NumberFormatException e) {
                    player.sendMessage("§cInvalid number.");
                }
            }
            case "anim" -> {
                if (args.length < 3) return true;
                LemonNpcData npc = npcManager.getNpc(id);
                if (npc == null) {
                    player.sendMessage("§cNPC not found.");
                    return true;
                }
                npcManager.setAnimation(npc, args[2]);
                player.sendMessage("§aAnimation set to §f" + args[2].toUpperCase());
            }
            case "skin" -> {
                if (args.length < 3) return true;
                LemonNpcData npc = npcManager.getNpc(id);
                if (npc == null) {
                    player.sendMessage("§cNPC not found.");
                    return true;
                }
                String skinType = args[2].toUpperCase();
                npcManager.setSkinType(npc, skinType);
                player.sendMessage("§aSkin type of §f" + id + " §aset to §f" + skinType);
            }
            case "hologram" -> {
                if (args.length < 3) return true;
                LemonNpcData npc = npcManager.getNpc(id);
                if (npc == null) {
                    player.sendMessage("§cNPC not found.");
                    return true;
                }
                if (args[2].equalsIgnoreCase("none") || args[2].equalsIgnoreCase("clear")) {
                    npc.setLinkedHologram(null);
                    player.sendMessage("§aUnlinked hologram from §f" + id);
                } else {
                    npc.setLinkedHologram(args[2]);
                    player.sendMessage("§aLinked FancyHologram §f" + args[2] + " §ato NPC §f" + id);
                }
                npcManager.saveAll();
            }
        }
        return true;
    }
}
