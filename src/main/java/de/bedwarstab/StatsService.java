package de.bedwarstab;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Holt Sterne und FKDR einzeln und nacheinander von Hypixel und merkt sie sich, wie es deren API-Regeln verlangen. */
public class StatsService {
    private static final long KEEP_MILLIS = Duration.ofHours(12).toMillis(), SPACING_MILLIS = 200;
    private record Cached(Stats stats, long time) { }

    private final Path file;
    private final Supplier<String> key;
    private final Consumer<String> problem;
    private final Map<UUID, Cached> cache = new ConcurrentHashMap<>();
    private final Set<UUID> requested = ConcurrentHashMap.newKeySet();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "BedwarsTab-Stats");
        thread.setDaemon(true);
        return thread;
    });
    private HttpClient client;
    private volatile String rejectedKey = "";
    private volatile long pausedUntil;

    StatsService(Path file, Supplier<String> key, Consumer<String> problem) {
        this.file = file;
        this.key = key;
        this.problem = problem;
        worker.execute(this::load);
    }

    /** null, solange nichts bekannt ist. Loest bei Bedarf eine Abfrage aus und blockiert nie. */
    Stats get(UUID id) {
        Cached cached = cache.get(id);
        if (cached != null && System.currentTimeMillis() - cached.time() < KEEP_MILLIS) return cached.stats();
        String current = key.get().trim();
        // Echte Accounts haben UUID-Version 4, fuer alle anderen gibt es keine Werte
        if (!current.isEmpty() && !current.equals(rejectedKey) && id.version() == 4
                && System.currentTimeMillis() >= pausedUntil && requested.add(id)) worker.execute(() -> request(id));
        return cached == null ? null : cached.stats();
    }

    private void request(UUID id) {
        try {
            String current = key.get().trim();
            Cached known = cache.get(id);
            if (current.isEmpty() || current.equals(rejectedKey) || System.currentTimeMillis() < pausedUntil) return;
            if (known != null && System.currentTimeMillis() - known.time() < KEEP_MILLIS) return;
            if (client == null) client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.hypixel.net/v2/player?uuid=" + id))
                    .header("API-Key", current).header("User-Agent", "BedwarsTab").timeout(Duration.ofSeconds(10)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            switch (response.statusCode()) {
                case 200 -> {
                    cache.put(id, new Cached(StatsParser.parse(response.body()), System.currentTimeMillis()));
                    save();
                }
                case 403 -> {
                    rejectedKey = current;
                    problem.accept("invalidKey");
                }
                case 429 -> pause(response.headers().firstValue("RateLimit-Reset").orElse("60"));
                default -> pause("30");
            }
            Thread.sleep(SPACING_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException e) {
            pause("30");
        } finally {
            requested.remove(id);
        }
    }

    private void pause(String seconds) {
        long wait = seconds.matches("\\d{1,4}") ? Long.parseLong(seconds) : 60;
        pausedUntil = System.currentTimeMillis() + Math.max(1, wait) * 1000;
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties saved = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            saved.load(reader);
            for (String id : saved.stringPropertyNames()) {
                String[] parts = saved.getProperty(id).split(";");
                long time = Long.parseLong(parts[2]);
                if (System.currentTimeMillis() - time < KEEP_MILLIS) {
                    cache.put(UUID.fromString(id), new Cached(new Stats(Integer.parseInt(parts[0]), Double.parseDouble(parts[1])), time));
                }
            }
        } catch (IOException | RuntimeException e) {
            cache.clear(); // Der Zwischenspeicher ist entbehrlich
        }
    }

    private void save() throws IOException {
        Properties saved = new Properties();
        cache.forEach((id, cached) -> {
            if (cached.stats() != null && System.currentTimeMillis() - cached.time() < KEEP_MILLIS) {
                saved.setProperty(id.toString(), cached.stats().level() + ";" + cached.stats().fkdr() + ";" + cached.time());
            }
        });
        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file)) {
            saved.store(writer, null);
        }
    }
}
