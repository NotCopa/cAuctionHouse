package dev.NoCoPa.cAuctionHouse.log;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class ActionLog {

    private final CAuctionHouse plugin;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "cAuctionHouse-log");
        t.setDaemon(true);
        return t;
    });

    public ActionLog(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    public void log(String action, String player, UUID uuid, Map<String, Object> fields) {
        if (!plugin.settings().loggingEnabled) {
            return;
        }
        long now = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        sb.append("- time: ").append(quote(plugin.formats().date(now, plugin.settings().logDateFormat))).append('\n');
        sb.append("  iso: ").append(quote(Instant.ofEpochMilli(now).toString())).append('\n');
        sb.append("  player: ").append(quote(player)).append('\n');
        sb.append("  uuid: ").append(quote(uuid == null ? "console" : uuid.toString())).append('\n');
        sb.append("  action: ").append(quote(action)).append('\n');
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            Object value = entry.getValue();
            sb.append("  ").append(entry.getKey()).append(": ");
            if (value instanceof Number || value instanceof Boolean) {
                sb.append(value);
            } else {
                sb.append(quote(String.valueOf(value)));
            }
            sb.append('\n');
        }
        String text = sb.toString();
        File target = new File(plugin.getDataFolder(), plugin.settings().logFile);
        executor.execute(() -> {
            try {
                File parent = target.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                Files.writeString(target.toPath(), text, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not write log entry: " + ex.getMessage());
            }
        });
    }

    public void close() {
        executor.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
