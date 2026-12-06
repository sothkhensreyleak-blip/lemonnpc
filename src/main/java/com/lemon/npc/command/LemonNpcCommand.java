package com.lemon.npc.command;

import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.manager.OrbitRingManager;
import com.lemon.npc.model.OrbitRingData;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class LemonNpcCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "help", "create", "delete", "move", "scroll", "speed", "item", "list"
    );

    private final OrbitRingManager ringManager;
    private final FancyNpcsHook hook;

    public LemonNpcCommand(OrbitRingManager ringManager, FancyNpcsHook hook) {
        this.ringManager = ringManager;
        this.hook = hook;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6=== LemonNPC Commands ===");
        player.sendMessage("§e/lnpc help §7- បង្ហាញបញ្ជី command");
        player.sendMessage("§e/lnpc create <ringName> [hand|MATERIAL] §7- បង្កើត ring មានឈ្មោះ");
        player.sendMessage("§e/lnpc delete <ringName> §7- លុប ring");
        player.sendMessage("§e/lnpc move <ringName> <npcName|here> §7- ដាក់លើ NPC ឬផ្លាស់ទី");
        player.sendMessage("§e/lnpc scroll <ringName> <scale> §7- កែទំហំ item (ឧទាហរណ៍ 0.5, 1.0)");
        player.sendMessage("§e/lnpc item <ringName> <hand|MATERIAL> §7- ដាក់ item (ប្រើ hand យក item ក្នុងដៃ)");
        player.sendMessage("§e/lnpc speed <ringName> <set|add> <value> §7- កែល្បឿនវិល");
        player.sendMessage("§e/lnpc list §7- មើល ring ទាំងអស់");
    }

    private Material resolveItemArg(Player player, String arg) {
        if ("hand".equalsIgnoreCase(arg)) {
            ItemStack inHand = player.getInventory().getItemInMainHand();
            if (inHand.getType() == Material.AIR || !inHand.getType().isItem()) {
                return null;
            }
            return inHand.getType();
        }
        Material mat = Material.matchMaterial(arg.toUpperCase(Locale.ROOT));
        if (mat == null || !mat.isItem()) {
            return null;
        }
        return mat;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        if (args.length < 1 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("list".equals(sub)) {
            player.sendMessage("§aRings (" + ringManager.getAllRings().size() + "):");
            for (OrbitRingData ring : ringManager.getAllRings()) {
                String target = ring.getAttachedNpcName() != null
                        ? "NPC:" + ring.getAttachedNpcName()
                        : "Standalone";
                player.sendMessage("§7- §e" + ring.getRingName()
                        + " §7| item=§f" + ring.getOrbitItem().name()
                        + " §7| scale=§f" + ring.getItemScale()
                        + " §7| drop=§f" + ring.getHeightDrop()
                        + " §7| speed=§f" + ring.getOrbitSpeed()
                        + " §7| target=§b" + target);
            }
            return true;
        }

        if (args.length < 2) {
            sendHelp(player);
            return true;
        }

        String ringName = args[1];

        switch (sub) {
            case "create" -> {
                Material initial = Material.DIAMOND;
                if (args.length >= 3) {
                    Material resolved = resolveItemArg(player, args[2]);
                    if (resolved == null) {
                        player.sendMessage("§cInvalid item or empty hand. Hold an item or type a valid material.");
                        return true;
                    }
                    initial = resolved;
                }
                ringManager.createRing(ringName, player.getLocation(), initial);
                player.sendMessage("§aCreated ring §e" + ringName + " §awith item §f" + initial.name());
            }
            case "delete", "remove" -> {
                ringManager.removeRing(ringName);
                player.sendMessage("§cDeleted ring §e" + ringName);
            }
            case "item" -> {
                if (args.length < 3) {
                    player.sendMessage("§eUsage: /lnpc item <ringName> <hand|MATERIAL>");
                    return true;
                }
                OrbitRingData ring = ringManager.getRing(ringName);
                if (ring == null) {
                    player.sendMessage("§cRing §e" + ringName + " §cnot found.");
                    return true;
                }
                Material mat = resolveItemArg(player, args[2]);
                if (mat == null) {
                    player.sendMessage("§cInvalid item or empty hand.");
                    return true;
                }
                ringManager.setRingItem(ring, mat);
                player.sendMessage("§aSet ring §e" + ringName + " §aitem to §f" + mat.name());
            }
            case "scroll" -> {
                if (args.length < 3) {
                    player.sendMessage("§eUsage: /lnpc scroll <ringName> <scale>");
                    return true;
                }
                OrbitRingData ring = ringManager.getRing(ringName);
                if (ring == null) {
                    player.sendMessage("§cRing §e" + ringName + " §cnot found.");
                    return true;
                }
                try {
                    float scale = Float.parseFloat(args[2]);
                    ringManager.setScrollScale(ring, scale);
                    player.sendMessage("§aSet ring §e" + ringName + " §ascale to §f" + ring.getItemScale());
                } catch (NumberFormatException e) {
                    player.sendMessage("§cInvalid scale number (e.g. 0.5, 0.75, 1.0).");
                }
            }
            case "speed" -> {
                if (args.length < 4) {
                    player.sendMessage("§eUsage: /lnpc speed <ringName> <set|add> <value>");
                    return true;
                }
                OrbitRingData ring = ringManager.getRing(ringName);
                if (ring == null) {
                    player.sendMessage("§cRing §e" + ringName + " §cnot found.");
                    return true;
                }
                try {
                    double val = Double.parseDouble(args[3]);
                    if (args[2].equalsIgnoreCase("set")) {
                        ringManager.setSpeedExact(ring, val);
                    } else if (args[2].equalsIgnoreCase("add")) {
                        ringManager.adjustSpeed(ring, val);
                    }
                    player.sendMessage("§aRing §e" + ringName + " §aspeed is now §f" + ring.getOrbitSpeed());
                } catch (NumberFormatException e) {
                    player.sendMessage("§cInvalid number.");
                }
            }
            case "move", "attach" -> {
                String target = (args.length >= 3) ? args[2] : "here";
                String result = ringManager.moveOrAttachRing(ringName, target, player.getLocation());
                if ("RING_NOT_FOUND".equals(result)) {
                    player.sendMessage("§cRing §e" + ringName + " §cnot found.");
                } else if (result.startsWith("LIMIT_REACHED:")) {
                    String max = result.split(":")[1];
                    player.sendMessage("§cNPC limit reached! Max rings per NPC in config.yml is §f" + max);
                } else if ("ATTACHED_NPC".equals(result)) {
                    player.sendMessage("§aMoved ring §e" + ringName + " §aonto NPC §f" + target);
                } else {
                    player.sendMessage("§aMoved ring §e" + ringName + " §ato your location.");
                }
            }
            default -> sendHelp(player);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (String s : SUBCOMMANDS) {
                if (s.startsWith(prefix)) suggestions.add(s);
            }
            for (OrbitRingData r : ringManager.getAllRings()) {
                if (r.getRingName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    suggestions.add(r.getRingName());
                }
            }
            return suggestions;
        }

        if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            for (OrbitRingData r : ringManager.getAllRings()) {
                if (r.getRingName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    suggestions.add(r.getRingName());
                }
            }
            return suggestions;
        }

        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[2].toLowerCase(Locale.ROOT);
            if ("item".equals(sub) || "create".equals(sub)) {
                if ("hand".startsWith(prefix)) suggestions.add("hand");
                for (String preset : Arrays.asList("GRASS_BLOCK", "RED_BED", "DIAMOND", "GOLD_INGOT", "AMETHYST_CLUSTER")) {
                    if (preset.toLowerCase(Locale.ROOT).startsWith(prefix)) suggestions.add(preset);
                }
            } else if ("move".equals(sub)) {
                if ("here".startsWith(prefix)) suggestions.add("here");
                for (String npcName : hook.getAllNpcNames()) {
                    if (npcName.toLowerCase(Locale.ROOT).startsWith(prefix)) suggestions.add(npcName);
                }
            } else if ("scroll".equals(sub)) {
                for (String sc : Arrays.asList("0.35", "0.5", "0.75", "1.0")) {
                    if (sc.startsWith(prefix)) suggestions.add(sc);
                }
            } else if ("speed".equals(sub)) {
                for (String op : Arrays.asList("set", "add")) {
                    if (op.startsWith(prefix)) suggestions.add(op);
                }
            }
        }
        return suggestions;
    }
}
