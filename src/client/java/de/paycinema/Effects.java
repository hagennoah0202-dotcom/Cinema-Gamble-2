package de.paycinema;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Locale;
import java.util.Random;

/**
 * Zeichnet eine Zahlung: zuerst ein vorgerendertes 3D-Intro mit eigenem Übergang,
 * dann die Hauptszene mit dem Betrag, zum Schluss ein Ausblenden.
 * Farben und Deckkraft stecken in den Bildern. Ein- und Ausblenden läuft über schwarze Flächen.
 */
final class Effects {
    /** Länge des Intros in Sekunden. */
    static final float INTRO_TIME = 1.0f;
    /** Zeitpunkt des Aufpralls bzw. Zerbrechens im Intro (Bild 6 von 24). */
    static final float IMPACT_TIME = 0.25f;

    private static final int FRAMES = 24;
    private static final int COLS = 6;
    private static final int FW = 480;
    private static final int FH = 270;
    private static final int SHEET_W = FW * COLS;
    private static final int SHEET_H = FH * 4;

    private static final String[] INTROS = {"shatter", "impact", "gears"};
    private static final String[] BACKGROUNDS = {"bg0", "bg1", "bg2"};
    private static final String[] GLOWS = {"glow_ice", "glow_fire", "glow_gold"};
    private static final String[] RAYS = {"ray_ice", "ray_fire", "ray_gold"};
    private static final String[] SLOGANS = {"REALITÄT ZERBROCHEN", "DER TITAN ZAHLT", "ZEIT IST GELD"};
    private static final int[] ACCENTS = {0x9FF6FF, 0xFFA020, 0xFFD24A};

    private static final String GLYPHS = "0123456789$.,KMBT";
    private static final int[] ADVANCE = {108, 96, 99, 102, 110, 101, 105, 102, 104, 106, 101, 48, 56, 132, 140, 109, 120};

    static void draw(GuiGraphics g, int variant, float t, String name, String raw, double value) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        float u = Math.min(w / 420f, h / 240f);
        if (t < INTRO_TIME) {
            drawIntro(g, variant, t, w, h, u);
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        float a = t - INTRO_TIME;
        float fade = clamp((Cinema.LENGTH - t) / 0.5f);

        background(g, variant, w, h, a);
        tex(g, "vignette", cx, cy, w * 1.1f, h * 1.1f, 0);

        g.pose().pushMatrix();
        float ruck = clamp(1 - a / 0.4f) * 12 * u;
        g.pose().translate((float) Math.sin(a * 90) * ruck, (float) Math.cos(a * 70) * ruck);
        if (variant == 0) decorIce(g, w, h, u, a);
        else if (variant == 1) decorFire(g, w, h, u, a);
        else decorGears(g, w, h, u, a);

        float slam = 1 + 2.5f * (1 - clamp(a / 0.3f));
        float p = clamp((a - 0.2f) / 1.3f);
        float pulse = p < 1 ? 1 : 1 + 0.03f * (float) Math.sin(a * 6);
        String shown = Cinema.format(p < 1 ? value * (1 - Math.pow(1 - p, 3)) : value);
        amount3d(g, variant == 0 ? "ice" : "gold", "$" + shown, cx, cy + 4 * u, 62 * u * slam * pulse, w * 0.9f);

        float sweep = (a * 0.7f) % 2.4f - 1.2f;
        tex(g, "streak", cx + sweep * w * 0.45f, cy + 4 * u, 320 * u, 240 * u, 0);
        head(g, name, cx, cy, u, a);
        if (a > 0.5f) {
            float ta = clamp((a - 0.5f) / 0.4f);
            text(g, name, cx, cy + 50 * u, 2.6f * u, argb(ta, 0xFFFFFF));
            text(g, SLOGANS[variant], cx, cy + 78 * u, 1.3f * u, argb(ta, ACCENTS[variant]));
            text(g, "LEGENDÄRE ZAHLUNG", cx, cy - 108 * u, 1.6f * u, argb(ta, ACCENTS[variant]));
        }
        g.pose().popMatrix();

        float flash = clamp(1 - (t - INTRO_TIME) / 0.35f);
        if (flash > 0) g.fill(0, 0, w, h, argb(0.85f * flash, 0xFFFFFF));
        if (fade < 1) g.fill(0, 0, w, h, argb(1 - fade, 0x000000));
    }

    private static void drawIntro(GuiGraphics g, int variant, float t, int w, int h, float u) {
        float p = clamp(t / INTRO_TIME) * (FRAMES - 1);
        int i = Math.min((int) p, FRAMES - 1);
        float shake = variant == 2 ? 0 : impact(t) * 14 * u;
        g.pose().pushMatrix();
        g.pose().translate((float) Math.sin(t * 61) * shake, (float) Math.cos(t * 47) * shake);
        frame(g, INTROS[variant], i, w, h);
        g.pose().popMatrix();
        float dark = clamp(1 - t / 0.12f);
        if (dark > 0) g.fill(0, 0, w, h, argb(dark, 0x000000));
    }

    /** Stärke des Aufpralls: 0 davor, 1 im Moment des Aufpralls, danach abklingend. */
    private static float impact(float t) {
        return clamp((t - IMPACT_TIME) / 0.04f) * clamp(1 - (t - IMPACT_TIME) / 0.5f);
    }

    private static void frame(GuiGraphics g, String name, int index, int w, int h) {
        float s = Math.max(w / (float) FW, h / (float) FH) * 1.04f;
        region(g, "intro/" + name, SHEET_W, SHEET_H, (index % COLS) * FW, (index / COLS) * FH, FW, FH,
                w / 2f, h / 2f, FW * s, FH * s);
    }

    /** Zeichnet einen Ausschnitt eines Bildstreifens, Mitte bei (x, y). */
    private static void region(GuiGraphics g, String name, int texW, int texH, int u0, int v0, int rw, int rh,
                               float x, float y, float width, float height) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(width / rw, height / rh);
        g.blit(RenderPipelines.GUI_TEXTURED, id(name), -rw / 2, -rh / 2, u0, v0, rw, rh, texW, texH);
        g.pose().popMatrix();
    }

    /** Zeichnet ein ganzes Bild, Mitte bei (x, y), optional gedreht. */
    private static void tex(GuiGraphics g, String name, float x, float y, float width, float height, float angle) {
        if (width < 1 || height < 1) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate(angle);
        g.pose().scale(width / 512f, height / 512f);
        g.blit(RenderPipelines.GUI_TEXTURED, id(name), -256, -256, 0, 0, 512, 512, 512, 512);
        g.pose().popMatrix();
    }

    /** Der Betrag aus 3D-Ziffern, Mitte bei (cx, cy). */
    private static void amount3d(GuiGraphics g, String sheet, String s, float cx, float cy, float height, float maxWidth) {
        String label = s.toUpperCase(Locale.ROOT);
        int total = 0;
        for (char c : label.toCharArray()) {
            int i = GLYPHS.indexOf(c);
            if (i >= 0) total += ADVANCE[i];
        }
        float scale = height / 224f;
        if (total * scale > maxWidth) scale = maxWidth / total;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(scale, scale);
        int x = -total / 2;
        for (char c : label.toCharArray()) {
            int i = GLYPHS.indexOf(c);
            if (i < 0) continue;
            g.blit(RenderPipelines.GUI_TEXTURED, id(sheet), x + ADVANCE[i] / 2 - 88, -112, i * 176, 0, 176, 224, 176 * 17, 224);
            x += ADVANCE[i];
        }
        g.pose().popMatrix();
    }

    private static void text(GuiGraphics g, String s, float x, float y, float scale, int color) {
        if ((color >>> 24) < 64) return; // Minecraft macht Text mit wenig Deckkraft voll sichtbar
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, s, -font.width(s) / 2, -4, color, true);
        g.pose().popMatrix();
    }

    private static void head(GuiGraphics g, String name, float cx, float cy, float u, float a) {
        var connection = Minecraft.getInstance().getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(name);
        int size = (int) (34 * u * clamp(a * 4));
        if (info != null && size > 0) {
            PlayerFaceRenderer.draw(g, info.getSkin(), (int) cx - size / 2, (int) (cy - 62 * u) - size / 2, size);
        }
    }

    private static void background(GuiGraphics g, int variant, int w, int h, float a) {
        float bw = Math.max(w, h * 16 / 9f) * (1.04f + a * 0.01f);   // langsame Kamerafahrt
        tex(g, BACKGROUNDS[variant], w / 2f, h / 2f, bw, bw * 9 / 16f, 0);
        g.fill(0, 0, w, h, argb(0.25f, 0x000000));                  // Text besser lesbar
    }

    private static void decorIce(GuiGraphics g, int w, int h, float u, float a) {
        float pulse = 0.85f + 0.15f * (float) Math.sin(a * 3);
        tex(g, GLOWS[0], w / 2f, h / 2f, 560 * u * pulse, 360 * u * pulse, 0);
        rays(g, w, h, u, a, RAYS[0]);
        particles(g, w, h, u, a, GLOWS[0], false);
    }

    private static void decorFire(GuiGraphics g, int w, int h, float u, float a) {
        float flicker = 0.85f + 0.15f * (float) (Math.sin(a * 11) * Math.sin(a * 4.3));
        tex(g, GLOWS[1], w / 2f, h * 0.92f, w * 1.1f * flicker, h * 0.9f, 0);
        particles(g, w, h, u, a, GLOWS[1], true);
    }

    private static void decorGears(GuiGraphics g, int w, int h, float u, float a) {
        String gear = "gear" + ((int) (a * 12) % 8);   // 8 Bilder decken einen Zahnschritt ab
        tex(g, GLOWS[2], w / 2f, h / 2f, 420 * u, 260 * u, 0);
        tex(g, "clock", w / 2f, h / 2f, 300 * u, 300 * u, 0);
        tex(g, gear, w * 0.12f, h * 0.22f, 170 * u, 170 * u, 0);
        tex(g, gear, w * 0.88f, h * 0.8f, 220 * u, 220 * u, 0);
        tex(g, gear, w * 0.9f, h * 0.14f, 110 * u, 110 * u, 0);
    }

    private static void rays(GuiGraphics g, int w, int h, float u, float a, String name) {
        for (int i = 0; i < 12; i++) {
            double d = i * Math.PI / 6 + a * 0.25;
            float len = h * 0.9f;
            tex(g, name, w / 2f + (float) Math.sin(d) * len / 2, h / 2f - (float) Math.cos(d) * len / 2,
                    70 * u, len, (float) d);
        }
    }

    /** Funken oder Glut, die sich über den Bildschirm bewegen. */
    private static void particles(GuiGraphics g, int w, int h, float u, float a, String name, boolean rising) {
        Random r = new Random(11);
        for (int i = 0; i < 50; i++) {
            float x = r.nextFloat() * w;
            float speed = 20 + r.nextFloat() * 60;
            float phase = r.nextFloat() * h;
            float size = (3 + r.nextFloat() * 8) * u / 3;
            float travel = (phase + a * speed) % h;
            float y = rising ? h - travel : travel;
            float sway = (float) Math.sin(a * 2 + i) * 8 * u;
            tex(g, name, x + sway, y, size, size, 0);
        }
    }

    private static float clamp(float f) {
        return Math.max(0, Math.min(1, f));
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (clamp(alpha) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("paycinema", "textures/" + name + ".png");
    }
}
