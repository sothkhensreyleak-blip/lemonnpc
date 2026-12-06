package com.lemon.npc.command;

import com.lemon.npc.hook.FancyNpcsHook;
import com.lemon.npc.manager.OrbitRingManager;
import com.lemon.npc.model.OrbitRingData;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LemonNpcCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "help", "create", "delete", "move", "scroll", "speed", "item", "effect", "sound", "list"
    );

    private static final Map<String, String> POPULAR_SOUNDS = new LinkedHashMap<>();
    static {
        POPULAR_SOUNDS.put("ENTITY_VINDICATOR_AMBIENT", "សំឡេង Vindicator និយាយ/បញ្ចេញសំឡេងគំរាមស្រាល");
        POPULAR_SOUNDS.put("ENTITY_VINDICATOR_CELEBRATE", "សំឡេង Vindicator សើច/អបអរជ័យជម្នះ");
        POPULAR_SOUNDS.put("ENTITY_VINDICATOR_HURT", "សំឡេង Vindicator ពេលត្រូវវាយ/រងរបួស");
        POPULAR_SOUNDS.put("ENTITY_VINDICATOR_DEATH", "សំឡេង Vindicator ពេលស្លាប់");
        POPULAR_SOUNDS.put("ENTITY_PLAYER_LEVELUP", "សំឡេងឡើង Level របស់ Player (ពិរោះ/រំភើប)");
        POPULAR_SOUNDS.put("ENTITY_EXPERIENCE_ORB_PICKUP", "សំឡេងរើស XP (ting/ding ស្រាលៗ)");
        POPULAR_SOUNDS.put("BLOCK_ANVIL_LAND", "សំឡេងដែក/ដុំធ្ងន់ធ្លាក់ប៉ះដី (CLANG)");
        POPULAR_SOUNDS.put("ENTITY_GENERIC_EXPLODE", "សំឡេងផ្ទុះធំ/កម្លាំងប៉ះទង្គិច");
        POPULAR_SOUNDS.put("ENTITY_ENDER_DRAGON_GROWL", "សំឡេងនាគគ្រហឹមធំ/គួរឱ្យកោតសរសើរ");
        POPULAR_SOUNDS.put("ENTITY_LIGHTNING_BOLT_THUNDER", "សំឡេងផ្គរលាន់/ផ្លេកបន្ទោរ");
        POPULAR_SOUNDS.put("UI_TOAST_CHALLENGE_COMPLETE", "សំឡេងបញ្ចប់បេសកកម្ម/Achievement ធំ");
        POPULAR_SOUNDS.put("BLOCK_NOTE_BLOCK_PLING", "សំឡេងតន្ត្រី Pling ភ្លឺច្បាស់");
    }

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
        player.sendMessage("§e/lnpc move <ringName> <npcName|here> §7- ដាក់លើ NPC ឬផ្លាស់ទីមកទីតាំងអ្នកឈរ");
        player.sendMessage("§e/lnpc scroll <ringName> <scale> §7- កែទំហំ item");
        player.sendMessage("§e/lnpc item <ringName> <hand|MATERIAL> §7- ដាក់ item");
        player.sendMessage("§e/lnpc speed <ringName> <set|add> <value> §7- កែល្បឿនវិល");
        player.sendMessage("§e/lnpc effect <ringName> vindicator <on|off> §7- បើក/បិទ effect ផ្សែង Vindicator លើដី");
        player.sendMessage("§e/lnpc sound <ringName|here> <SOUND_NAME|list> [volume] [pitch] §7- ចាក់/មើលសំឡេង Minecraft");
        player.sendMessage("§e/lnpc list §7- មើល ring ទាំងអស់");
    }

    private void sendSoundGuide(Player player) {
        player.sendMessage("§6=== Minecraft Sounds Guide ===");
        for (Map.Entry<String, String> entry : POPULAR_SOUNDS.entrySet()) {
            player.sendMessage("§e" + entry.getKey() + " §7- §f" + entry.getValue());
        }
        player.sendMessage("§7អ្នកក៏អាចវាយឈ្មោះ Sound ណាមួយក្នុង Minecraft (ឧទាហរណ៍ §eENTITY_VILLAGER_YES§7, §eBLOCK_CHEST_OPEN§7) បានដែរ!");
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
                        + " §7| vindicator=§f" + (ring.isVindicatorEffectEnabled() ? "ON" : "OFF")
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
                        player.sendMessage("§cInvalid item or empty hand.");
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
                    player.sendMessage("§cInvalid scale number.");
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
                    player.sendMessage("§aMoved ring §e" + ringName + " §ato your current location (here).");
                }
            }
            case "effect" -> {
                if (args.length < 3) {
                    player.sendMessage("§eUsage: /lnpc effect <ringName> vindicator <on|off>");
                    return true;
                }
                OrbitRingData ring = ringManager.getRing(ringName);
                if (ring == null) {
                    player.sendMessage("§cRing §e" + ringName + " §cnot found.");
                    return true;
                }
                String mode = (args.length >= 4) ? args[3].toLowerCase(Locale.ROOT) : "on";
                if ("vindicator".equalsIgnoreCase(args[2])) {
                    boolean enabled = !"off".equals(mode) && !"false".equals(mode);
                    ringManager.setVindicatorEffect(ring, enabled);
                    player.sendMessage("§aVindicator ground smoke effect on §e" + ringName + " §ais now §f" + (enabled ? "ON" : "OFF"));
                } else {
                    player.sendMessage("§eSupported effect right now: §fvindicator §7(/lnpc effect <ring> vindicator <on|off>)");
                }
            }
            case "sound" -> {
                if (args.length < 3 || "list".equalsIgnoreCase(args[2])) {
                    sendSoundGuide(player);
                    return true;
                }
                OrbitRingData ring = ringManager.getRing(ringName);
                if (ring == null && !"here".equalsIgnoreCase(ringName)) {
                    player.sendMessage("§cRing §e" + ringName + " §cnot found. Use a ring name or §ehere§c.");
                    return true;
                }
                Sound sound = ringManager.resolveSound(args[2]);
                if (sound == null) {
                    player.sendMessage("§cUnknown sound §f" + args[2] + "§c. Use §e/lnpc sound list <sound> list §cto view sounds.");
                    return true;
                }
                float volume = 1.0f;
                float pitch = 1.0f;
                if (args.length >= 4) {
                    try { volume = Float.parseFloat(args[3]); } catch (NumberFormatException ignored) {}
                }
                if (args.length >= 5) {
                    try { pitch = Float.parseFloat(args[4]); } catch (NumberFormatException ignored) {}
                }
                var loc = (ring != null && ring.getFixedLocation() != null) ? ring.getFixedLocation() : player.getLocation();
                ringManager.playMinecraftSound(loc, sound.name(), volume, pitch);
                String desc = POPULAR_SOUNDS.getOrDefault(sound.name(), "សំឡេង Minecraft: " + sound.name());
                player.sendMessage("§aPlayed sound §e" + sound.name() + " §7(" + desc + ")");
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
            if ("sound".equalsIgnoreCase(args[0]) && "here".startsWith(prefix)) {
                suggestions.add("here");
            }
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
            } else if ("effect".equals(sub)) {
                if ("vindicator".startsWith(prefix)) suggestions.add("vindicator");
            } else if ("sound".equals(sub)) {
                if ("list".startsWith(prefix)) suggestions.add("list");
                for (String sName : POPULAR_SOUNDS.keySet()) {
                    if (sName.toLowerCase(Locale.ROOT).startsWith(prefix)) suggestions.add(sName);
                }
                for (Sound s : Sound.values()) {
                    if (suggestions.size() >= 35) break;
                    if (s.name().toLowerCase(Locale.ROOT).startsWith(prefix) && !suggestions.contains(s.name())) {
                        suggestions.add(s.name());
                    }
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
        } else if (args.length == 4 && "effect".equalsIgnoreCase(args[0])) {
            String prefix = args[3].toLowerCase(Locale.ROOT);
            for (String state : Arrays.asList("on", "off")) {
                if (state.startsWith(prefix)) suggestions.add(state);
            }
        }
        return suggestions;
    }
}
