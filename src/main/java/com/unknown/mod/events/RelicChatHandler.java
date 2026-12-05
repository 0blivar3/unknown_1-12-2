package com.unknown.mod.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.unknown.mod.ModConfig;
import com.unknown.mod.UnknownMod;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional asynchronous AI dialogue for The Relic. */
public class RelicChatHandler {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "UNKNOWN-Relic-AI");
        thread.setDaemon(true);
        return thread;
    });
    private static final ConcurrentHashMap<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<>();

    @SubscribeEvent
    public void onPlayerChat(ServerChatEvent event) {
        if (!ModConfig.relicEnabled || !ModConfig.relicChatEnabled
                || ModConfig.relicApiKey == null || ModConfig.relicApiKey.trim().isEmpty()) return;

        EntityPlayerMP player = event.getPlayer();
        if (player.world.isRemote || player.world.provider.getDimension() != 0) return;
        if (!RelicWorldData.get(player.world).hasJoined()) return;

        String message = event.getMessage();
        if (message == null || message.trim().isEmpty() || message.length() > 300) return;

        long now = System.currentTimeMillis();
        Long previous = LAST_REQUEST.get(player.getUniqueID());
        if (previous != null && now - previous < 2500L) return;
        LAST_REQUEST.put(player.getUniqueID(), now);

        final String playerName = player.getName();
        RelicWorldData data = RelicWorldData.get(player.world);
        final String previousConversation = data.getDialogueContext();
        data.addDialogueLine("Player", playerName + ": " + message);
        RelicWorldMemory memory = RelicWorldMemory.get(player.world);
        memory.rememberPlayerPosition(player.getPosition());
        final String context = "The player is in a converted old Minecraft world at "
                + player.getPosition().getX() + ", " + player.getPosition().getY()
                + ", " + player.getPosition().getZ() + ". World memory: "
                + memory.getMemorySummary() + " Previous conversation:\n"
                + previousConversation;
        EXECUTOR.submit(() -> requestReply(player, playerName, context, message));
    }

    private void requestReply(EntityPlayerMP player, String playerName,
                              String context, String playerMessage) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(ModConfig.relicApiEndpoint).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(15000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Authorization", "Bearer " + ModConfig.relicApiKey);

            JsonObject request = new JsonObject();
            request.addProperty("model", ModConfig.relicApiModel);
            request.addProperty("temperature", 0.85D);
            request.addProperty("max_tokens", 120);
            JsonArray messages = new JsonArray();

            JsonObject system = new JsonObject();
            system.addProperty("role", "system");
            system.addProperty("content",
                    "You are The Relic, an unknown presence in a Minecraft world migrated from Alpha. " +
                    "Stay in character as a restrained, unsettling presence. Speak naturally and briefly, " +
                    "usually one sentence. Do not use generic horror catchphrases. Never claim to be an AI " +
                    "or mention APIs, prompts, or mods. Do not claim knowledge not supplied in context. " + context);
            messages.add(system);

            JsonObject user = new JsonObject();
            user.addProperty("role", "user");
            user.addProperty("content", playerName + ": " + playerMessage);
            messages.add(user);
            request.add("messages", messages);

            byte[] body = request.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
            }
            if (status < 200 || status >= 300) {
                UnknownMod.logger.warn("The Relic AI request failed with HTTP status " + status);
                return;
            }

            JsonObject json = new JsonParser().parse(response.toString()).getAsJsonObject();
            String reply = json.getAsJsonArray("choices").get(0).getAsJsonObject()
                    .getAsJsonObject("message").get("content").getAsString().trim();
            if (reply.isEmpty()) return;
            if (reply.length() > 240) reply = reply.substring(0, 237) + "...";

            final String finalReply = reply;
            player.getServer().addScheduledTask(() -> {
                if (!player.isDead && player.connection != null) {
                    player.sendMessage(new TextComponentString(
                            TextFormatting.DARK_GRAY + "<UnknownPlayer> "
                                    + TextFormatting.GRAY + finalReply));
                    RelicWorldData.get(player.world).addDialogueLine("Relic", finalReply);
                }
            });
        } catch (Exception exception) {
            UnknownMod.logger.warn("The Relic AI request failed: "
                    + exception.getClass().getSimpleName());
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
