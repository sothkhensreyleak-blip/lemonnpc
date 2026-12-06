package com.lemon.npc.command;

import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.manager.NpcManager;
import com.lemon.npc.model.CoupledNpcConfig;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;

public class LemonNpcCommand implements CommandExecutor {
    private final NpcManager npcManager;
    private final FancyNpcsHook hook;

    public LemonNpcCommand(NpcManager npcManager, FancyNpcsHook hook) {
        this.npcManager = npcManager;
        this.hook = hook;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage("§e/lnpc attach <fancyNpcName>");
            player.sendMessage("§e/lnpc detach <fancyNpcName>");
            player.sendMessage("§e/lnpc action <fancyNpcName> <command...>");
            player.sendMessage("§e/lnpc item <fancyNpcName> <MATERIAL>");
            player.sendMessage("§e/lnpc speed <fancyNpcName> <set|add> <value>");
            player.sendMessage("§e/lnpc list");
            return true;
        }

        String sub = args[0].toLowerCase();
        if ("list".equals(sub)) {
            player.sendMessage("§aCoupled FancyNpcs (" + npcManager.getAllCoupled().size() + "):");
            for (CoupledNpcConfig cfg : npcManager.getAllCoupled()) {
                player.sendMessage("§7- §f" + cfg.getFancyNpcName()
                        + " §8(item=" + cfg.getOrbitItem().name()
                        + ", speed=" + cfg.getOrbitSpeed()
                        + ", action=" + (cfg.getActionCommand().isBlank() ? "none" : cfg.getActionCommand()) + ")");
            }
            return true;
        }

        if (args.length < 2) {
            player.sendMessage("§cPlease specify the FancyNpcs NPC name.");
            return true;
        }

        String npcName = args[1];

        switch (sub) {
            case "attach" -> {
                if (!hook.findNpc(npcName).isPresent()) {
                    player.sendMessage("§cFancyNpcs NPC §f" + npcName + " §cnot found! Create it with /fnpc create " + npcName + " first.");
                    return true;
                }
                boolean ok = npcManager.attachToFancyNpc(npcName);
                if (ok) {
                    player.sendMessage("§aAttached LemonNPC to FancyNpcs NPC §f" + npcName);
                } else {
                    player.sendMessage("§cCould not attach to §f" + npcName);
                }
            }
            case "detach" -> {
                npcManager.detachFromFancyNpc(npcName);
                player.sendMessage("§eDetached LemonNPC from §f" + npcName);
            }
            case "action" -> {
                if (args.length < 3) {
                    player.sendMessage("§eUsage: /lnpc action <fancyNpcName> <command...>");
                    return true;
                }
                CoupledNpcConfig cfg = npcManager.getCoupled(npcName);
                if (cfg == null) {
                    player.sendMessage("§cNPC is not attached yet. Run §e/lnpc attach " + npcName + " §cfirst.");
                    return true;
                }
                String actionCmd = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                npcManager.setActionCommand(cfg, actionCmd);
                player.sendMessage("§aSet action for §f" + npcName + " §ato: §f" + actionCmd);
            }
            case "item" -> {
                if (args.length < 3) return true;
                CoupledNpcConfig cfg = npcManager.getCoupled(npcName);
                if (cfg == null) {
                    player.sendMessage("§cNPC is not attached yet. Run §e/lnpc attach " + npcName + " §cfirst.");
                    return true;
                }
                Material mat = Material.matchMaterial(args[2].toUpperCase());
                if (mat == null || !mat.isItem()) {
                    player.sendMessage("§cInvalid item material.");
                    return true;
                }
                npcManager.setOrbitItem(cfg, mat);
                player.sendMessage("§aSet orbiting item on §f" + npcName + " §ato §f" + mat.name());
            }
            case "speed" -> {
                if (args.length < 4) return true;
                CoupledNpcConfig cfg = npcManager.getCoupled(npcName);
                if (cfg == null) {
                    player.sendMessage("§cNPC is not attached yet. Run §e/lnpc attach " + npcName + " §cfirst.");
                    return true;
                }
                try {
                    double val = Double.parseDouble(args[3]);
                    if (args[2].equalsIgnoreCase("set")) {
                        npcManager.setOrbitSpeedExact(cfg, val);
                    } else if (args[2].equalsIgnoreCase("add")) {
                        npcManager.adjustOrbitSpeed(cfg, val);
                    }
                    player.sendMessage("§aOrbit speed on §f" + npcName + " §ais now §f" + cfg.getOrbitSpeed());
                } catch (NumberFormatException e) {
                    player.sendMessage("§cInvalid number.");
                }
            }
            default -> player.sendMessage("§cUnknown subcommand.");
        }
        return true;
    }
}
