package de.paycinema;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Random;

final class Cinema {
    private record Pay(String name, String raw, double value, int tier) {}

    private static final ArrayDeque<Pay> QUEUE = new ArrayDeque<>();
    private static final int[] COLORS = {0x55FF77, 0x55DDFF, 0xCC66FF, 0xFFCC33};
    private static final String[] TITLES = {"ZAHLUNG ERHALTEN", "FETTE ZAHLUNG", "MEGA ZAHLUNG", "LEGENDÄRE ZAHLUNG"};
    private static Pay current;
    private static long start;
    private static int step;
    private static int nextVariant, variant;

    static void add(String name, String raw) {
        double v = parse(raw);
        if (v < 200_000 || QUEUE.size() >= 20) return; // erst ab 200K
        int tier = 3; // ab 200K immer die grossen Effekte
        QUEUE.add(new Pay(name, raw, v, tier));
    }

    private static double parse(String s) {
        s = s.toUpperCase(Locale.ROOT).replace("$", "");
        double mult = 1;
        int i = s.isEmpty() ? -1 : "KMBT".indexOf(s.charAt(s.length() - 1));
        if (i >= 0) {
            mult = Math.pow(1000, i + 1);
            s = s.substring(0, s.length() - 1).replace(',', '.');
        } else if (s.matches("\\d{1,3}([.,]\\d{3})+")) {
            s = s.replaceAll("[.,]", "");
        } else if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
            s = s.replace(".", "").replace(',', '.');
        } else {
            s = s.replace(",", "");
        }
        try {
            return Double.parseDouble(s) * mult;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String format(double v) {
        String[] unit = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        return String.format(Locale.GERMANY, i == 0 ? "%.0f" : "%.2f", v) + unit[i];
    }

    private static void sound(SoundEvent s, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch));
    }

    private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }
    private static int argb(float alpha, int rgb) { return ((int) (clamp(alpha) * 255) << 24) | rgb; }

    private static void text(GuiGraphics g, String s, float x, float y, float scale, int color) {
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, s, -font.width(s) / 2, -4, color, true);
        g.pose().popMatrix();
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        long now = System.currentTimeMillis();
        if (current == null) {
            current = QUEUE.poll();
            if (current == null) return;
            start = now;
            step = 0;
            if (current.tier == 3) variant = nextVariant++ % 3;
            sound(current.tier == 3 ? SoundEvents.GLASS_BREAK : SoundEvents.ENDER_DRAGON_GROWL, current.tier == 3 ? 0.6f : 1.4f);
        }
        float t = (now - start) / 1000f;
        float length = current.tier == 3 ? 7.5f : 4.5f;
        if (t >= length) { current = null; return; }

        // Sound-Abfolge: Einschlag, Fanfare, Feuerwerk
        if (step == 0 && t > (current.tier == 3 ? 1.0f : 0.5f)) { step++; sound(SoundEvents.GENERIC_EXPLODE.value(), 0.8f); }
        if (step == 1 && t > 1.0f) { step++; sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f); }
        if (step == 2 && t > 2.4f) { step++; sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1f); }

        if (current.tier == 3) {
            Effects.draw(g, variant, t, length, start, current.name, current.raw);
            return;
        }

        int w = g.guiWidth(), h = g.guiHeight();
        int color = COLORS[current.tier];
        float fade = clamp(t / 0.3f) * clamp((length - t) / 0.6f);
        float cx = w / 2f, cy = h / 2f;

        // Abdunkeln und Kinobalken
        g.fill(0, 0, w, h, argb(0.55f * fade, 0));
        int bar = (int) (h * 0.13f * fade);
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);

        // Drehende Lichtstrahlen
        int rays = 10 + current.tier * 4;
        for (int i = 0; i < rays; i++) {
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) (i * Math.PI * 2 / rays) + t * 0.4f);
            for (int s = 1; s <= 8; s++) {
                g.fill(s * w / 16, -s, (s + 1) * w / 16, s, argb(0.18f * fade * (1 - s / 10f), color));
            }
            g.pose().popMatrix();
        }

        // Geldregen
        ItemStack[] loot = {new ItemStack(Items.EMERALD), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND)};
        Random r = new Random(start);
        int count = 30 + current.tier * 35;
        for (int i = 0; i < count && fade > 0.5f; i++) {
            float x = r.nextFloat() * w, speed = 50 + r.nextFloat() * 110;
            float y = (r.nextFloat() * h + t * speed) % (h + 20) - 20;
            g.renderItem(loot[i % loot.length], (int) (x + Math.sin(t * 3 + i) * 6), (int) y);
        }

        // Explosion aus Funken beim Einschlag
        float boom = t - 0.5f;
        if (boom > 0 && boom < 1.5f) {
            for (int i = 0; i < 90; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                float d = (40 + r.nextFloat() * w / 2f) * (float) (1 - Math.pow(1 - boom / 1.5f, 3));
                int x = (int) (cx + Math.cos(a) * d), y = (int) (cy + Math.sin(a) * d);
                g.fill(x, y, x + 3, y + 3, argb(1 - boom / 1.5f, color));
            }
        }

        // Texte: Titel, Name knallt rein, Betrag zaehlt hoch
        float base = Math.min(1f, w / 420f);
        if (t > 0.2f) text(g, TITLES[current.tier], cx, cy - 55 * base, 2f * base, argb(fade, color));
        if (t > 0.5f) {
            float slam = 1 + 4 * (1 - clamp((t - 0.5f) / 0.25f));
            text(g, current.name, cx, cy - 18 * base, 4f * base * slam, argb(fade, 0xFFFFFF));
        }
        if (t > 1.0f) {
            float p = clamp((t - 1.0f) / 1.4f);
            String amount = p < 1 ? format(current.value * (1 - Math.pow(1 - p, 3))) : current.raw;
            float pulse = p < 1 ? 1 : 1 + 0.05f * (float) Math.sin(t * 8);
            text(g, "hat dir gezahlt", cx, cy + 10 * base, 1.2f * base, argb(fade, 0xBBBBBB));
            text(g, "$ " + amount, cx, cy + 36 * base, 3.5f * base * pulse, argb(fade, color));
        }

        // Weisser Blitz und Fortschrittsleiste
        if (boom > 0 && boom < 0.3f) g.fill(0, 0, w, h, argb(0.8f * (1 - boom / 0.3f), 0xFFFFFF));
        g.fill(0, h - bar, (int) (w * t / length), h - bar + 2, argb(fade, color));
    }
}
