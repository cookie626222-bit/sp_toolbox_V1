package me.sptools;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class Toolbox {
    public static boolean finder, xray, aim, fastPlace, counters;

    private static final int MAX_HITS = 400;
    private static final List<Hit> finderHits = new ArrayList<>();
    private static final List<Hit> oreHits = new ArrayList<>();
    private static boolean keyWasDown;
    private static int ticks;

    private record Hit(BlockPos pos, int color) {}

    /** True only in your own world that is not opened to LAN. */
    public static boolean allowed(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        return server != null && !server.isPublished();
    }

    public static void tick(Minecraft mc) {
        boolean down = InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (down && !keyWasDown && mc.screen == null && mc.player != null) {
            if (allowed(mc)) mc.setScreen(new MenuScreen());
            else mc.player.displayClientMessage(Component.literal("Toolbox only works in singleplayer"), true);
        }
        keyWasDown = down;

        if (mc.player == null || mc.level == null || !allowed(mc)) {
            finderHits.clear();
            oreHits.clear();
            return;
        }
        ticks++;
        if ((finder || xray) && ticks % 20 == 0) scan(mc);
        if (aim && mc.screen == null) aimAtMob(mc);
        if (counters && ticks % 10 == 0) showCounters(mc.player);
        draw(mc);
    }

    private static int finderColor(BlockState s) {
        if (s.is(Blocks.ENDER_CHEST)) return 0xFFAA00FF;
        if (s.is(Blocks.DISPENSER)) return 0xFFFFFFFF;
        if (s.is(Blocks.NETHERITE_BLOCK)) return 0xFFFF3030;
        return 0;
    }

    private static int oreColor(BlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.ANCIENT_DEBRIS) return 0xFFB06030;
        if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE) return 0xFF30FFFF;
        if (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE) return 0xFF30FF30;
        if (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE) return 0xFFFFD700;
        if (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE) return 0xFFD8AF93;
        return 0;
    }

    private static void scan(Minecraft mc) {
        finderHits.clear();
        oreHits.clear();
        BlockPos me = mc.player.blockPosition();
        int cx = me.getX() >> 4, cz = me.getZ() >> 4;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section.hasOnlyAir()
                            || !section.maybeHas(s -> finderColor(s) != 0 || oreColor(s) != 0)) continue;
                    int baseY = SectionPos.sectionToBlockCoord(mc.level.getSectionYFromSectionIndex(i));
                    for (int bx = 0; bx < 16; bx++)
                        for (int by = 0; by < 16; by++)
                            for (int bz = 0; bz < 16; bz++) {
                                BlockState s = section.getBlockState(bx, by, bz);
                                int f = finderColor(s), o = oreColor(s);
                                if (f == 0 && o == 0) continue;
                                BlockPos pos = new BlockPos((x << 4) + bx, baseY + by, (z << 4) + bz);
                                if (f != 0 && finderHits.size() < MAX_HITS) finderHits.add(new Hit(pos, f));
                                // X-ray only boxes ores within 32 blocks, to keep the screen readable
                                if (o != 0 && pos.closerThan(me, 32) && oreHits.size() < MAX_HITS)
                                    oreHits.add(new Hit(pos, o));
                            }
                }
            }
        }
    }

    private static void draw(Minecraft mc) {
        try (var ignored = mc.collectPerTickGizmos()) {
            if (finder) {
                Vec3 start = mc.player.getEyePosition().add(mc.player.getViewVector(1.0F));
                for (Hit h : finderHits) {
                    Gizmos.line(start, Vec3.atCenterOf(h.pos), h.color, 2.0F).setAlwaysOnTop();
                    Gizmos.cuboid(new AABB(h.pos), GizmoStyle.stroke(h.color)).setAlwaysOnTop();
                }
            }
            if (xray) {
                for (Hit h : oreHits)
                    Gizmos.cuboid(new AABB(h.pos), GizmoStyle.stroke(h.color)).setAlwaysOnTop();
            }
        }
    }

    // Mobs only: players are never targeted
    private static void aimAtMob(Minecraft mc) {
        LocalPlayer p = mc.player;
        Mob best = null;
        double bestDist = 36; // 6 blocks, squared
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Mob m) || !m.isAlive() || !p.hasLineOfSight(m)) continue;
            double d = p.distanceToSqr(m);
            if (d < bestDist) { bestDist = d; best = m; }
        }
        if (best == null) return;
        Vec3 to = best.getBoundingBox().getCenter().subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        float yawDiff = ((yaw - p.getYRot()) % 360 + 540) % 360 - 180;
        p.setYRot(p.getYRot() + yawDiff * 0.35F);
        p.setXRot(p.getXRot() + (pitch - p.getXRot()) * 0.35F);
    }

    private static int count(LocalPlayer p, Item item) {
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    private static void showCounters(LocalPlayer p) {
        StringBuilder text = new StringBuilder("Totems " + count(p, Items.TOTEM_OF_UNDYING)
                + " | Crystals " + count(p, Items.END_CRYSTAL)
                + " | Anchors " + count(p, Items.RESPAWN_ANCHOR) + " | Armour");
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.isDamageableItem())
                text.append(' ').append(100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage()).append('%');
            else text.append(" -");
        }
        p.displayClientMessage(Component.literal(text.toString()), true);
    }
}
