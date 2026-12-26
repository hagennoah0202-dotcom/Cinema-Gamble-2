package de.paycinema;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PayCinema implements ClientModInitializer {
    private static final List<Pattern> PATTERNS = new ArrayList<>();
    private static final String DEFAULTS = """
            # Eine Regex pro Zeile, mit den Gruppen name und amount
            ^(?<name>\\.?\\w{2,16}) paid you \\$ ?(?<amount>[\\d.,]+[KMBTkmbt]?)
            ^(?<name>\\.?\\w{2,16}) hat dir \\$? ?(?<amount>[\\d.,]+[KMBTkmbt]?)\\$? (?:gezahlt|bezahlt|gesendet|überwiesen)
            ^Du hast \\$? ?(?<amount>[\\d.,]+[KMBTkmbt]?)\\$? von (?<name>\\.?\\w{2,16}) erhalten
            ^You (?:have )?received \\$? ?(?<amount>[\\d.,]+[KMBTkmbt]?)\\$? from (?<name>\\.?\\w{2,16})
            """;

    @Override
    public void onInitializeClient() {
        loadPatterns();
        // Nur Server-Nachrichten, damit normaler Spielerchat nichts faken kann
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String text = ChatFormatting.stripFormatting(message.getString()).trim();
            for (Pattern p : PATTERNS) {
                Matcher m = p.matcher(text);
                if (m.find()) {
                    Cinema.add(m.group("name"), m.group("amount"));
                    return;
                }
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("paycinema", "show"), Cinema::render);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("paytest")
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .then(ClientCommandManager.argument("betrag", StringArgumentType.word())
                                        .executes(c -> {
                                            Cinema.add(StringArgumentType.getString(c, "name"),
                                                    StringArgumentType.getString(c, "betrag"));
                                            return 1;
                                        })))));
    }

    private static void loadPatterns() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("paycinema.txt");
        List<String> lines = DEFAULTS.lines().toList();
        try {
            if (Files.exists(file)) lines = Files.readAllLines(file);
            else Files.writeString(file, DEFAULTS);
        } catch (Exception e) {
            System.err.println("[PayCinema] Config: " + e);
        }
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) continue;
            try {
                PATTERNS.add(Pattern.compile(line.trim()));
            } catch (Exception e) {
                System.err.println("[PayCinema] Ungueltige Regex: " + line);
            }
        }
    }
}
