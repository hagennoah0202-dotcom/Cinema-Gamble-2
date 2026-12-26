package de.paycinema;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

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
            g.fillGradient(-30, -30, w + 30, h + 30, argb(fade, 0x020818), argb(fade, 0x0B3A66));
            for (int i = 0; i < 22; i++) {                 // Kristallsaeulen
                float x = r.nextFloat() * w, height = h * (0.2f + r.nextFloat() * 0.6f);
                line(g, x, h + 10, x + r.nextFloat() * 60 - 30, h - height * clamp(a * 2),
                        6 + r.nextInt(14), argb(0.35f * fade, 0x55BBFF));
            }
            diamond(g, cx, cy - 62 * u, 52 * u * clamp(a * 4), t, fade);
        } else if (variant == 1) {
            accent = 0xFFA020;
            slogan = "DER TITAN ZAHLT";
            g.fill(-30, -30, w + 30, h + 30, argb(0.7f * fade, 0x1A0800));
            for (int i = 0; i < 14; i++) {                 // Lavarisse
                float x = cx, y = h * 0.82f;
                double dir = i * Math.PI * 2 / 14;
                for (int s = 0; s < 6; s++) {
                    float nx = x + (float) Math.cos(dir) * w / 12f * clamp(a * 2) + r.nextInt(17) - 8;
                    float ny = y + (float) Math.sin(dir) * h / 24f * clamp(a * 2) + r.nextInt(11) - 5;
                    line(g, x, y, nx, ny, 3, argb(fade, 0xFF6A00));
                    x = nx;
                    y = ny;
                }
            }
            float drop = clamp(a / 0.35f);                 // zwei Riesenfaeuste
            fist(g, (int) (w * 0.02f), (int) (-h * 0.5f + drop * drop * h * 0.95f), (int) (70 * u), fade);
            fist(g, (int) (w * 0.98f - 70 * u), (int) (-h * 0.7f + drop * drop * h * 1.15f), (int) (70 * u), fade);
        } else {
            accent = 0xFFD24A;
            slogan = "ZEIT IST GELD";
            g.fill(-30, -30, w + 30, h + 30, argb(0.92f * fade, 0x140E08));
            gear(g, w * 0.08f, h * 0.2f, 55 * u, t, fade);
            gear(g, w * 0.92f, h * 0.8f, 70 * u, -t * 0.7f, fade);
            float rad = 112 * u * clamp(a * 2.5f);
            circle(g, cx, cy, rad + 7 * u, argb(fade, 0xC8962E));
            circle(g, cx, cy, rad, argb(fade, 0x10246B));
            for (int i = 0; i < 12; i++) {                 // Ziffernstriche
                double d = i * Math.PI / 6;
                line(g, cx + (float) Math.cos(d) * rad * 0.82f, cy + (float) Math.sin(d) * rad * 0.82f,
                        cx + (float) Math.cos(d) * rad * 0.95f, cy + (float) Math.sin(d) * rad * 0.95f,
                        3, argb(fade, 0xFFD24A));
            }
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

        // Riesiger 3D-Betrag, Name und Spruch
        float slam = 1 + 3 * (1 - clamp(a / 0.25f));
        for (int i = 4; i >= 0; i--) {
            int c = i == 0 ? accent : (accent >> 1) & 0x7F7F7F;
            text(g, "$" + amount, cx + i * 1.5f * u, cy + 2 * u + i * 1.5f * u, 6 * u * slam, argb(fade, c));
        }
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

    private static void circle(GuiGraphics g, float cx, float cy, float rad, int color) {
        for (int y = (int) -rad; y <= rad; y++) {
            int half = (int) Math.sqrt(Math.max(0, rad * rad - y * y));
            g.fill((int) cx - half, (int) cy + y, (int) cx + half, (int) cy + y + 1, color);
        }
    }

    private static void diamond(GuiGraphics g, float cx, float cy, float rad, float t, float fade) {
        int[] rainbow = {0x66E0FF, 0xB58CFF, 0xFF8AD8, 0xFFE27A, 0x7DFFB0, 0x4FA8FF};
        int top = (int) (-rad * 0.6f);
        for (int y = top; y < rad; y++) {
            float half = y < 0 ? rad * (1 + y / (rad * 1.5f)) : rad * (1 - y / rad);
            for (int i = 0; i < 6; i++) {
                int x1 = (int) (cx - half + i * half / 3), x2 = (int) (cx - half + (i + 1) * half / 3);
                int c = rainbow[Math.floorMod(i + (int) (t * 5) + (y < 0 ? 0 : 3), 6)];
                g.fill(x1, (int) cy + y, x2, (int) cy + y + 1, argb(fade, c));
            }
        }
    }

    private static void gear(GuiGraphics g, float cx, float cy, float rad, float angle, float fade) {
        for (int i = 0; i < 12; i++) {
            double d = angle + i * Math.PI / 6;
            line(g, cx, cy, cx + (float) Math.cos(d) * rad * 1.25f, cy + (float) Math.sin(d) * rad * 1.25f,
                    (int) (rad * 0.25f), argb(fade, 0xD9A62E));
        }
        circle(g, cx, cy, rad, argb(fade, 0xD9A62E));
        circle(g, cx, cy, rad * 0.65f, argb(fade, 0x3A2A0C));
        circle(g, cx, cy, rad * 0.2f, argb(fade, 0xFFD24A));
    }

    private static void fist(GuiGraphics g, int x, int y, int s, float fade) {
        g.fill(x + s / 5, y - s * 3, x + s * 4 / 5, y, argb(fade, 0x6E6660));       // Arm
        g.fill(x, y, x + s, y + s, argb(fade, 0x8C827A));                          // Faust
        for (int i = 1; i < 4; i++) {
            g.fill(x + i * s / 4, y + s / 2, x + i * s / 4 + 2, y + s, argb(fade, 0x3A332E));
        }
        g.fill(x, y + s / 2, x + s, y + s / 2 + 3, argb(fade, 0xFF7A10));           // Glut
        g.fill(x + s / 3, y - s, x + s / 3 + 3, y + s / 3, argb(fade, 0xFF7A10));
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
