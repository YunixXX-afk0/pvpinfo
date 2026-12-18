package com.pvpinfo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;

public class PvpInfoClient implements ClientModInitializer {

    private static PlayerEntity lastTarget;
    private static long lastTargetTime;
    private static final long KEEP_MS = 4000;

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof PlayerEntity p && p != player) {
                lastTarget = p;
                lastTargetTime = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register(PvpInfoClient::render);
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;

        drawPing(ctx, mc, tr);

        PlayerEntity target = null;
        Entity looked = mc.targetedEntity;
        long now = System.currentTimeMillis();
        if (looked instanceof PlayerEntity p && p != mc.player) {
            target = p;
            lastTarget = p;
            lastTargetTime = now;
        } else if (lastTarget != null && now - lastTargetTime < KEEP_MS
                && lastTarget.isAlive() && !lastTarget.isRemoved()) {
            target = lastTarget;
        }
        if (target == null) return;

        drawTarget(ctx, mc, tr, target);
    }

    private static void drawPing(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        int ping = -1;
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) ping = entry.getLatency();
        }
        String text = ping >= 0 ? "Ping: " + ping + " ms" : "Ping: -";
        int color = ping < 0 ? 0xAAAAAA : ping < 60 ? 0x55FF55 : ping < 120 ? 0xFFFF55 : 0xFF5555;
        int w = tr.getWidth(text);
        ctx.fill(2, 2, 2 + w + 8, 2 + 13, 0x90000000);
        ctx.drawText(tr, text, 6, 5, color, true);
    }

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, TextRenderer tr, PlayerEntity t) {
        int panelW = 130, panelH = 78;
        int x = mc.getWindow().getScaledWidth() / 2 + 24;
        int y = mc.getWindow().getScaledHeight() / 2 - panelH / 2;

        ctx.fill(x, y, x + panelW, y + panelH, 0x90000000);

        ctx.drawText(tr, tr.trimToWidth(t.getName().getString(), panelW - 8), x + 4, y + 4, 0xFFFFFF, true);

        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        float abs = t.getAbsorptionAmount();
        float ratio = Math.min(1f, hp / max);
        int barColor = ratio > 0.66f ? 0xFF55FF55 : ratio > 0.33f ? 0xFFFFFF55 : 0xFFFF5555;
        int barX = x + 4, barY = y + 16, barW = panelW - 8;
        ctx.fill(barX, barY, barX + barW, barY + 8, 0xFF303030);
        ctx.fill(barX, barY, barX + (int) (barW * ratio), barY + 8, barColor);
        String hpText = String.format("%.1f / %.0f", hp, max) + (abs > 0 ? String.format(" +%.0f", abs) : "");
        ctx.drawText(tr, hpText, x + 4, y + 27, abs > 0 ? 0xFFAA00 : 0xFFFFFF, true);

        int iy = y + 40;
        for (int i = 0; i < ARMOR.length; i++) {
            int ix = x + 4 + i * 19;
            ctx.fill(ix - 1, iy - 1, ix + 17, iy + 17, 0x60FFFFFF);
            ItemStack s = t.getEquippedStack(ARMOR[i]);
            if (!s.isEmpty()) {
                ctx.drawItem(s, ix, iy);
                ctx.drawStackOverlay(tr, s, ix, iy);
            }
        }

        int hx = x + 4 + 4 * 19 + 6;
        ItemStack main = t.getMainHandStack();
        ItemStack off = t.getOffHandStack();
        ctx.fill(hx - 1, iy - 1, hx + 17, iy + 17, 0x60FFAA00);
        if (!main.isEmpty()) {
            ctx.drawItem(main, hx, iy);
            ctx.drawStackOverlay(tr, main, hx, iy);
        }
        int ox = hx + 19;
        if (ox + 17 < x + panelW) {
            ctx.fill(ox - 1, iy - 1, ox + 17, iy + 17, 0x60FFFFFF);
            if (!off.isEmpty()) {
                ctx.drawItem(off, ox, iy);
                ctx.drawStackOverlay(tr, off, ox, iy);
            }
        }

        String held = main.isEmpty() ? "El bos" : main.getName().getString();
        ctx.drawText(tr, tr.trimToWidth(held, panelW - 8), x + 4, y + 62, 0xFFAA00, true);
    }
                                     }
