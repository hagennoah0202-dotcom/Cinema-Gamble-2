package de.paycinema;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Random;

/** Die drei grossen Effekte ab 1M: Kristall, Titan, Uhr. */
final class Effects {
    static void draw(GuiGraphics g, int variant, float t, float length, long seed, String name, String amount) {
        int w = g.guiWidth(), h = g.guiHeight();
        float cx = w / 2f, cy = h / 2f;
        float u = Math.min(w / 420f, h / 240f);            // Skalierung
        float fade = clamp((length - t) / 0.6f);
        Random r = new Random(seed);

        // Phase 1: Die Scheibe bekommt Risse
        if (t < 1.0f) {
            cracks(g, w * 0.7f, h * 0.3f, clamp(t / 0.8f) * w, r, argb(1, 0xFFFFFF));
            return;
        }
        float a = t - 1.0f;
        g.pose().pushMatrix();
        if (a < 0.5f) {                                    // Wackeln beim Einschlag
            float s = (0.5f - a) * 24;
            g.pose().translate((float) Math.sin(a * 90) * s, (float) Math.cos(a * 70) * s);
        }

        int accent;
        String slogan;
        if (variant == 0) {
            accent = 0x9FF6FF;
            slogan = "REALITÄT ZERBROCHEN";
            background(g, 0, w, h, a, fade);
            float size = 125 * u * clamp(a * 4) * (1 + 0.03f * (float) Math.sin(t * 4));
            float bob = (float) Math.sin(t * 2) * 4 * u;
            tex(g, "glow", cx, cy - 62 * u + bob, size * 2.6f, size * 2.6f, 0, argb(0.7f * fade, 0x66CCFF));
            tex(g, "diamond" + ((int) (t * 14) % 12), cx, cy - 62 * u + bob, size * 1.15f, size * 1.15f, 0, argb(fade, 0xFFFFFF));
            for (int i = 0; i < 6; i++) {                  // Funkeln
                float blink = Math.max(0, (float) Math.sin(t * 6 + i * 1.7f));
                float x = cx + (float) Math.cos(i * 1.05f) * size * 0.45f;
                float y = cy - 62 * u + bob + (float) Math.sin(i * 1.05f) * size * 0.3f;
                tex(g, "ray", x, y, 5 * u, 34 * u * blink, 0, argb(fade, 0xFFFFFF));
                tex(g, "ray", x, y, 5 * u, 34 * u * blink, 1.5708f, argb(fade, 0xFFFFFF));
            }
        } else if (variant == 1) {
            accent = 0xFFA020;
            slogan = "DER TITAN ZAHLT";
            background(g, 1, w, h, a, fade);
            float drop = clamp(a / 0.35f);                 // zwei Riesenfaeuste
            float fs = 170 * u, fy = -fs + drop * drop * drop * (h * 0.72f + fs);
            for (int side = 0; side < 2; side++) {
                float x = side == 0 ? w * 0.13f : w * 0.87f;
                tex(g, "fist", x, fy - fs * 0.85f, fs * 0.9f, fs, 0, argb(fade, 0x777777));   // Arm
                tex(g, "fist", x, fy, fs, fs, side == 0 ? -0.12f : 0.12f, argb(fade, 0xFFFFFF));
                if (drop >= 1) tex(g, "glow", x, fy + fs * 0.45f, fs * 2.4f, fs, 0, argb(0.8f * fade, 0xFF7A10));
            }
            for (int i = 0; i < 70; i++) {                 // aufsteigende Glut
                float x = r.nextFloat() * w, speed = 25 + r.nextFloat() * 70;
                float y = h - ((r.nextFloat() * h + t * speed) % h);
                float sz = 3 + r.nextFloat() * 7;
                tex(g, "glow", x + (float) Math.sin(t * 2 + i) * 8, y, sz, sz, 0, argb(fade * y / h, 0xFFB040));
            }
        } else {
            accent = 0xFFD24A;
            slogan = "ZEIT IST GELD";
            background(g, 2, w, h, a, fade);
            String cog = "gear" + ((int) (t * 16) % 8);
            float g1 = 150 * u, g2 = 200 * u;
            tex(g, cog, w * 0.08f + 5, h * 0.2f + 7, g1, g1, 0, argb(0.5f * fade, 0));
            tex(g, cog, w * 0.08f, h * 0.2f, g1, g1, 0, argb(fade, 0xFFFFFF));
            tex(g, cog, w * 0.92f, h * 0.8f, g2, g2, 0, argb(fade, 0xFFFFFF));
            tex(g, cog, w * 0.9f, h * 0.15f, g1 * 0.6f, g1 * 0.6f, 0, argb(fade, 0xAAAAAA));
            float rad = 112 * u * clamp(a * 2.5f);
            tex(g, "glow", cx, cy, rad * 4, rad * 4, 0, argb(0.5f * fade, 0xFFC040));
            tex(g, "clock", cx, cy, rad * 2.15f, rad * 2.15f, 0, argb(fade, 0xFFFFFF));
            line(g, cx, cy, cx + (float) Math.cos(t * 5) * rad * 0.75f, cy + (float) Math.sin(t * 5) * rad * 0.75f,
                    3, argb(fade, 0xFFE9A0));
            line(g, cx, cy, cx + (float) Math.cos(t * 0.8f) * rad * 0.5f, cy + (float) Math.sin(t * 0.8f) * rad * 0.5f,
                    5, argb(fade, 0xFFE9A0));
        }

        // Kopf des Zahlers
        var connection = Minecraft.getInstance().getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(name);
        int head = (int) (34 * u * clamp(a * 4));
        if (info != null && head > 0 && fade > 0.5f) {
            PlayerFaceRenderer.draw(g, info.getSkin(), (int) cx - head / 2, (int) (cy - 62 * u) - head / 2, head);
        }

        tex(g, "vignette", cx, cy, w, h, 0, argb(fade, 0xFFFFFF));
        for (int i = 0; i < 12; i++) {
            double d = i * Math.PI / 6 + t * 0.25;
            float len = h * 0.9f;
            tex(g, "ray", cx + (float) Math.sin(d) * len / 2, cy - (float) Math.cos(d) * len / 2,
                    70 * u, len, (float) d, argb(0.13f * fade, accent));
        }
        tex(g, "glow", cx, cy, 330 * u, 130 * u, 0, argb(0.55f * fade, accent));

        // Riesiger 3D-Betrag, Name und Spruch
        float slam = 1 + 3 * (1 - clamp(a / 0.25f));
        amount3d(g, variant == 0 ? "ice" : "gold", "$" + amount, cx, cy + 4 * u, 62 * u * slam, w * 0.92f, fade);
        if (a > 0.4f) {
            int half = (int) (95 * u);
            g.fill((int) cx - half, (int) (cy + 36 * u), (int) cx + half, (int) (cy + 64 * u), argb(0.8f * fade, 0));
            text(g, name, cx, cy + 50 * u, 2.6f * u, argb(fade, 0xFFFFFF));
            text(g, slogan, cx, cy + 78 * u, 1.3f * u, argb(fade, accent));
            text(g, "LEGENDÄRE ZAHLUNG", cx, cy - 108 * u, 1.6f * u, argb(fade, accent));
        }

        // Fliegende Splitter und Blitz
        for (int i = 0; i < 40; i++) {
            double d = r.nextDouble() * Math.PI * 2;
            float dist = (60 + r.nextFloat() * w * 0.6f) * clamp(a / 1.5f);
            float x = cx + (float) Math.cos(d) * dist, y = cy + (float) Math.sin(d) * dist + a * a * 8;
            line(g, x, y, x + r.nextInt(21) - 10, y + r.nextInt(21) - 10, 2 + r.nextInt(5),
                    argb(clamp(1.6f - a) * fade, 0xDDF6FF));
        }
        g.pose().popMatrix();
        if (a < 0.35f) g.fill(0, 0, w, h, argb(1 - a / 0.35f, 0xFFFFFF));
    }

    private static void cracks(GuiGraphics g, float ox, float oy, float reach, Random r, int color) {
        for (int i = 0; i < 16; i++) {
            float x = ox, y = oy;
            double dir = i * Math.PI / 8 + r.nextFloat() * 0.3;
            for (int s = 0; s < 6; s++) {
                double d = dir + r.nextFloat() * 0.7 - 0.35;
                float nx = x + (float) Math.cos(d) * reach / 6, ny = y + (float) Math.sin(d) * reach / 6;
                line(g, x, y, nx, ny, s < 2 ? 2 : 1, color);
                x = nx;
                y = ny;
            }
        }
    }

    private static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int thick, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        g.pose().pushMatrix();
        g.pose().translate(x1, y1);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.fill(0, -thick / 2, (int) Math.ceil(Math.hypot(dx, dy)), -thick / 2 + thick, color);
        g.pose().popMatrix();
    }

    private static final String GLYPHS = "0123456789$.,KMBT";
    private static final int[] ADVANCE = {108, 96, 99, 102, 110, 101, 105, 102, 104, 106, 101, 48, 56, 132, 140, 109, 120};

    private static void amount3d(GuiGraphics g, String sheet, String s, float cx, float cy, float height, float maxWidth, float fade) {
        s = s.toUpperCase(java.util.Locale.ROOT);
        int total = 0;
        for (char c : s.toCharArray()) {
            int i = GLYPHS.indexOf(c);
            if (i >= 0) total += ADVANCE[i];
        }
        float scale = height / 224f;
        if (total * scale > maxWidth) scale = maxWidth / total;
        Identifier id = Identifier.fromNamespaceAndPath("paycinema", "textures/" + sheet + ".png");
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(scale, scale);
        int x = -total / 2;
        for (char c : s.toCharArray()) {
            int i = GLYPHS.indexOf(c);
            if (i < 0) continue;
            g.blit(RenderPipelines.GUI_TEXTURED, id, x + ADVANCE[i] / 2 - 88, -112, i * 176f, 0f, 176, 224,
                    176 * 17, 224, argb(fade, 0xFFFFFF));
            x += ADVANCE[i];
        }
        g.pose().popMatrix();
    }

    private static void background(GuiGraphics g, int i, int w, int h, float a, float fade) {
        float zoom = 1.08f + a * 0.015f;                   // langsame Kamerafahrt
        float width = Math.max(w, h * 16 / 9f) * zoom;
        tex(g, "bg" + i, w / 2f, h / 2f, width, width * 9 / 16f, 0, argb(fade, 0xFFFFFF));
    }

    private static void tex(GuiGraphics g, String name, float x, float y, float width, float height, float angle, int color) {
        if (width < 1 || height < 1) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate(angle);
        g.pose().scale(width / 512f, height / 512f);
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("paycinema", "textures/" + name + ".png"),
                -256, -256, 0f, 0f, 512, 512, 512, 512, color);
        g.pose().popMatrix();
    }

    private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }
    private static int argb(float alpha, int rgb) { return ((int) (clamp(alpha) * 255) << 24) | rgb; }

    private static void text(GuiGraphics g, String s, float x, float y, float scale, int color) {
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, s, -font.width(s) / 2, -4, color, false);
        g.pose().popMatrix();
    }
}
