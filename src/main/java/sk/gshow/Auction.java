package sk.gshow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Auction: pick a block, set a minimum price, and the highest bidder wins. */
public final class Auction {
    /** All the blocks you can put up for auction. */
    public static final List<String> BLOCKS = new ArrayList<>(List.of(
        "Acacia Log", "Amethyst Block", "Ancient Debris", "Andesite", "Bamboo Block", "Barrel",
        "Beacon", "Bedrock", "Bee Nest", "Bell", "Birch Log", "Black Concrete", "Black Shulker Box",
        "Blackstone", "Blast Furnace", "Blue Concrete", "Blue Ice", "Bone Block", "Bookshelf",
        "Brain Coral Block", "Brick", "Brown Concrete", "Budding Amethyst", "Cactus", "Cake",
        "Cartography Table", "Cauldron", "Chain", "Cherry Log", "Chest", "Chiseled Stone Bricks",
        "Clay", "Coal Block", "Coal Ore", "Cobbled Deepslate", "Cobblestone", "Cobweb", "Composter",
        "Conduit", "Copper Block", "Copper Ore", "Crafting Table", "Crimson Stem", "Crying Obsidian",
        "Cut Copper", "Cyan Concrete", "Dark Oak Log", "Dark Prismarine", "Deepslate",
        "Deepslate Diamond Ore", "Deepslate Gold Ore", "Deepslate Iron Ore", "Deepslate Redstone Ore",
        "Diamond Block", "Diamond Ore", "Diorite", "Dirt", "Dispenser", "Dragon Egg", "Dried Kelp Block",
        "Dripstone Block", "Dropper", "Emerald Block", "Emerald Ore", "Enchanting Table", "End Portal Frame",
        "End Stone", "Ender Chest", "Farmland", "Fletching Table", "Furnace", "Gilded Blackstone",
        "Glass", "Glass Pane", "Glowstone", "Gold Block", "Gold Ore", "Granite", "Grass Block", "Gravel",
        "Gray Concrete", "Green Concrete", "Grindstone", "Hanging Roots", "Hay Bale", "Honey Block",
        "Hopper", "Ice", "Iron Block", "Iron Ore", "Jack o'Lantern", "Jukebox", "Jungle Log", "Kelp Block",
        "Ladder", "Lapis Block", "Lapis Ore", "Lava", "Lectern", "Light Blue Concrete", "Light Gray Concrete",
        "Lily Pad", "Lime Concrete", "Lodestone", "Loom", "Magenta Concrete", "Magma Block", "Mangrove Log",
        "Melon", "Moss Block", "Mossy Cobblestone", "Mud", "Mycelium", "Nether Brick", "Nether Gold Ore",
        "Nether Quartz Ore", "Netherite Block", "Netherrack", "Note Block", "Oak Log", "Obsidian", "Orange Concrete",
        "Oxidized Copper", "Packed Ice", "Packed Mud", "Pink Concrete", "Podzol", "Polished Andesite",
        "Polished Deepslate", "Polished Diorite", "Polished Granite", "Prismarine", "Pumpkin", "Purple Concrete",
        "Purpur Block", "Quartz Block", "Rail", "Red Concrete", "Red Sand", "Redstone Block", "Redstone Lamp",
        "Redstone Ore", "Respawn Anchor", "Rooted Dirt", "Sculk", "Sculk Catalyst", "Sea Lantern", "Shroomlight",
        "Shulker Box", "Slime Block", "Smithing Table", "Smoker", "Smooth Stone", "Snow Block", "Soul Sand",
        "Sponge", "Spruce Log", "Stone", "Stone Bricks", "Stripped Oak Log", "TNT", "Terracotta", "Tuff",
        "Warped Stem", "Waxed Copper", "Wet Sponge", "White Concrete", "Wool", "Yellow Concrete"
    ));

    public static volatile boolean live;
    public static volatile String item = "Diamond Block";
    public static volatile String search = "";
    public static volatile long minPrice = 1_000_000L;
    public static volatile int seconds = 120;
    public static volatile long endsAt;
    public static volatile String topBidder = "";
    public static volatile long topBid;

    private Auction() { }

    /** Blocks matching what you typed in the search box. */
    public static List<String> matches() {
        String q = search.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return new ArrayList<>(BLOCKS);
        List<String> out = new ArrayList<>();
        for (String block : BLOCKS) if (block.toLowerCase(Locale.ROOT).contains(q)) out.add(block);
        return out;
    }

    public static void start() {
        topBid = 0;
        topBidder = "";
        endsAt = State.now() + Math.max(10, seconds) * 1000L;
        live = true;
    }

    public static void stop() {
        live = false;
    }

    /** Highest bid wins; only bids above the minimum count. */
    public static void bid(String user, long amount) {
        if (!live || amount < minPrice) return;
        if (amount >= topBid) {
            topBid = amount;
            topBidder = user;
        }
    }

    public static long secondsLeft() {
        return Math.max(0, (endsAt - State.now() + 999) / 1000);
    }

    public static float progress() {
        if (!live) return 1;
        long total = Math.max(1, seconds) * 1000L;
        return Math.max(0f, Math.min(1f, (endsAt - State.now()) / (float) total));
    }

    /** Called from the chat reader. */
    public static boolean chat(String user, String message) {
        if (!live) return false;
        String m = message.trim();
        String lower = m.toLowerCase(Locale.ROOT);
        if (lower.startsWith("!bid")) {
            String digits = m.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                try {
                    bid(user, Long.parseLong(digits));
                } catch (NumberFormatException ignored) {
                    // prilis velke cislo, ignorujeme
                }
            }
            return true;
        }
        if (lower.equals("!buy") || lower.startsWith("!buy ")) {
            if (!topBidder.isEmpty()) State.auctionWinner = topBidder;
            live = false;
            return true;
        }
        return false;
    }

    public static String money(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }
}
