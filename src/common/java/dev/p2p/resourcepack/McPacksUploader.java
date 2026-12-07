package dev.p2p.resourcepack;

import com.google.gson.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;

/** Official mcpacks.dev API: multipart POST /api/v1/packs, field "file". */
public final class McPacksUploader {
    public static final URI ENDPOINT = URI.create("https://mcpacks.dev/api/v1/packs");
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private record UploadKey(URI endpoint, Path receipts, String sha1) {}
    private static final Map<UploadKey, CompletableFuture<Result>> IN_FLIGHT = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final URI endpoint;
    public record Result(String url, String sha1, long bytes, Path receipt) {}

    public McPacksUploader() { this(ENDPOINT); }
    McPacksUploader(URI endpoint) { this.endpoint = endpoint; }

    public Result uploadCached(Path source, PackVerifier.Result verified, Path receipts)
            throws IOException, InterruptedException {
        Path snapshot = Files.createTempFile("p2p-pack-upload-", ".zip");
        try {
            var checked = PackVerifier.copyAndVerify(source.toRealPath(), snapshot);
            if (!checked.equals(verified)) throw new IOException("Selected ZIP changed. Select it again.");
            return uploadPrepared(snapshot, checked, receipts);
        } finally {
            Files.deleteIfExists(snapshot);
        }
    }

    // The caller owns a private, validated snapshot for the entire upload.
    Result uploadPrepared(Path snapshot, PackVerifier.Result verified, Path receipts)
            throws IOException, InterruptedException {
        var key = new UploadKey(endpoint, receipts.toAbsolutePath().normalize(), verified.sha1());
        var pending = new CompletableFuture<Result>();
        var existing = IN_FLIGHT.putIfAbsent(key, pending);
        if (existing != null) {
            try {
                return existing.get();
            } catch (ExecutionException e) {
                if (e.getCause() instanceof IOException io) throw io;
                throw new IOException("Concurrent upload did not complete.", e.getCause());
            }
        }

        try {
            var result = uploadOrReuse(snapshot, verified, key.receipts());
            pending.complete(result);
            return result;
        } catch (IOException | InterruptedException | RuntimeException | Error e) {
            pending.completeExceptionally(e);
            throw e;
        } finally {
            IN_FLIGHT.remove(key, pending);
        }
    }

    private Result uploadOrReuse(Path source, PackVerifier.Result verified, Path receipts)
            throws IOException, InterruptedException {
        var cached = findVerifiedReceipt(verified.sha1(), receipts);
        if (cached != null) {
            try {
                if (PackVerifier.verify(cached.url()).sha1().equals(verified.sha1())) {
                    return new Result(cached.url(), verified.sha1(), verified.bytes(), cached.receipt());
                }
            } catch (PackVerifier.HttpStatusException e) {
                if (e.status != 404 && e.status != 410) throw e;
            }
        }
        return post(source, verified, receipts);
    }

    private Result findVerifiedReceipt(String hash, Path receipts) throws IOException {
        if (!Files.isDirectory(receipts)) return null;
        try (var files = Files.newDirectoryStream(receipts, "upload-*.json")) {
            Result newest = null;
            java.nio.file.attribute.FileTime newestTime = null;
            for (Path receipt : files) {
                try {
                    var record = JsonParser.parseString(Files.readString(receipt)).getAsJsonObject();
                    if (!"verified".equals(record.get("status").getAsString())
                            || !hash.equals(record.get("sha1").getAsString())
                            || !endpoint.getHost().equalsIgnoreCase(record.get("service").getAsString())) continue;
                    String url = record.getAsJsonObject("data").get("download_url").getAsString();
                    if (!isServiceDownload(PackSettings.checkUrl(url))) continue;
                    var time = Files.getLastModifiedTime(receipt);
                    if (newestTime == null || time.compareTo(newestTime) > 0) {
                        newestTime = time;
                        newest = new Result(url, hash, 0, receipt);
                    }
                } catch (RuntimeException | IOException ignored) {
                    // Incomplete or unreadable receipts cannot be reused.
                }
            }
            return newest;
        }
    }

    private boolean isServiceDownload(URI download) {
        return endpoint.getScheme().equalsIgnoreCase(download.getScheme())
                && endpoint.getAuthority().equalsIgnoreCase(download.getAuthority());
    }

    public Result upload(Path source, String expectedSha1, Path receipts) throws IOException, InterruptedException {
        if (!Files.isRegularFile(source) || !source.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")) {
            throw new IOException("Select a ZIP file.");
        }
        Path snapshot = Files.createTempFile("p2p-pack-upload-", ".zip");
        try {
            var verified = PackVerifier.copyAndVerify(source.toRealPath(), snapshot);
            if (!verified.sha1().equals(expectedSha1)) throw new IOException("File changed. Select it again.");
            return post(snapshot, verified, receipts);
        } finally {
            Files.deleteIfExists(snapshot);
        }
    }

    static HttpResponse.BodySubscriber<String> uploadResponseBody() {
        // Keep the pre-existing response limit on Java 21, where BodyHandlers.limiting is unavailable.
        return new HttpResponse.BodySubscriber<>() {
            private final HttpResponse.BodySubscriber<String> body =
                    HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
            private Flow.Subscription subscription;
            private int remaining = 65_536;
            private boolean exceeded;

            @Override public CompletionStage<String> getBody() { return body.getBody(); }

            @Override public void onSubscribe(Flow.Subscription next) {
                subscription = next;
                body.onSubscribe(next);
            }

            @Override public void onNext(List<ByteBuffer> buffers) {
                if (exceeded) return;
                for (ByteBuffer buffer : buffers) {
                    if (buffer.remaining() > remaining) {
                        exceeded = true;
                        subscription.cancel();
                        body.onError(new IOException("Upload response exceeds 64 KiB."));
                        return;
                    }
                    remaining -= buffer.remaining();
                }
                body.onNext(buffers);
            }

            @Override public void onError(Throwable error) {
                if (!exceeded) body.onError(error);
            }

            @Override public void onComplete() {
                if (!exceeded) body.onComplete();
            }
        };
    }

    private Result post(Path snapshot, PackVerifier.Result verified, Path receipts)
            throws IOException, InterruptedException {
        byte[] random = new byte[24];
        new SecureRandom().nextBytes(random);
        String password = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String boundary = "P2PResourcePack" + UUID.randomUUID().toString().replace("-", "");
        String prefix = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"management_password\"\r\n\r\n"
                + password + "\r\n--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"resource-pack.zip\"\r\n"
                + "Content-Type: application/zip\r\n\r\n";
        var body = HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(prefix),
                HttpRequest.BodyPublishers.ofFile(snapshot), HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));

        // Save management credentials before sending; never put them in logs or the game config.
        Files.createDirectories(receipts);
        Path receipt = Files.createTempFile(receipts, "upload-", ".json");
        if (Files.getFileStore(receipt).supportsFileAttributeView("posix")) {
            Files.setPosixFilePermissions(receipt, PosixFilePermissions.fromString("rw-------"));
        }
        JsonObject record = new JsonObject();
        record.addProperty("service", endpoint.getHost());
        record.addProperty("sha1", verified.sha1());
        record.addProperty("management_password", password);
        record.addProperty("status", "pending");
        Files.writeString(receipt, JSON.toJson(record));

        HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofMinutes(3))
                .header("Accept", "application/json")
                .header("User-Agent", "P2P_ResourcePack/0.3.0")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).POST(body).build();
        var response = HTTP.send(request, info -> uploadResponseBody());
        record.addProperty("http_status", response.statusCode());
        record.addProperty("status", "response_received");
        if (response.statusCode() != 200 && response.statusCode() != 201) {
            record.addProperty("status", "failed");
            Files.writeString(receipt, JSON.toJson(record));
            throw new IOException("Upload returned HTTP " + response.statusCode() + ".");
        }
        JsonObject data;
        try {
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            if (!root.has("success") || !root.get("success").getAsBoolean()) throw new IllegalArgumentException();
            data = root.getAsJsonObject("data");
            // Preserve the receipt even if later integrity/download checks fail.
            record.add("data", data);
            Files.writeString(receipt, JSON.toJson(record));
            String url = data.get("download_url").getAsString();
            URI download = PackSettings.checkUrl(url);
            if (!isServiceDownload(download)) {
                throw new IllegalArgumentException("Unexpected download destination.");
            }
            String hash = data.get("sha1").getAsString();
            if (!verified.sha1().equalsIgnoreCase(hash)) throw new IllegalArgumentException("Uploaded hash mismatch.");
            var downloaded = PackVerifier.verify(url);
            if (!downloaded.sha1().equals(verified.sha1())) throw new IOException("Downloaded hash mismatch.");
            record.addProperty("status", "verified");
            Files.writeString(receipt, JSON.toJson(record));
            return new Result(url, verified.sha1(), verified.bytes(), receipt);
        } catch (RuntimeException e) {
            throw new IOException("Invalid upload response. See local upload receipt.", e);
        }
    }
}
