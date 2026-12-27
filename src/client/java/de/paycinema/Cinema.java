package de.paycinema;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayDeque;
import java.util.Locale;

/** Warteschlange und Ablauf der Zahlungsanimationen. */
final class Cinema {
    /** Gesamtlänge einer Animation in Sekunden. */
    static final float LENGTH = 6.5f;
    /** Ab diesem Betrag wird animiert. */
    private static final double MIN_AMOUNT = 200_000;

    private record Pay(String name, String raw, double value) {}

    private static final ArrayDeque<Pay> QUEUE = new ArrayDeque<>();
    private static Pay current;
    private static long start;
    private static int step;
    private static int variant;
    private static int nextVariant;

    static void add(String name, String raw) {
        double v = parse(raw);
        if (v < MIN_AMOUNT || QUEUE.size() >= 20) return;
        QUEUE.add(new Pay(name, raw, v));
    }

    static void render(GuiGraphics g, DeltaTracker delta) {
        long now = System.currentTimeMillis();
        if (current == null) {
            current = QUEUE.poll();
            if (current == null) return;
            start = now;
            step = 0;
            variant = nextVariant++ % 3;
            if (variant == 1) sound(SoundEvents.ENDER_DRAGON_GROWL, 0.5f);
            else sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, variant == 0 ? 1.4f : 0.9f);
        }
        float t = (now - start) / 1000f;
        if (t >= LENGTH) {
            current = null;
            return;
        }
        if (step == 0 && t > Effects.IMPACT_TIME) {
            step++;
            sound(SoundEvents.GENERIC_EXPLODE.value(), variant == 1 ? 0.6f : 1.6f);
        }
        if (step == 1 && t > Effects.INTRO_TIME) {
            step++;
            sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1f);
        }
        Effects.draw(g, variant, t, current.name(), current.raw(), current.value());
    }

    private static void sound(SoundEvent s, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch));
    }

    static double parse(String s) {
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

    static String format(double v) {
        String[] unit = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) {
            v /= 1000;
            i++;
        }
        return String.format(Locale.GERMANY, i == 0 ? "%.0f" : "%.2f", v) + unit[i];
    }
}
