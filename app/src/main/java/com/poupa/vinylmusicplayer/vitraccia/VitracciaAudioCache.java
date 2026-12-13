// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: atomic blocks, a bounded disk cache and exactly one cancellable prediction.
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Consumer;
import okhttp3.Call;
import okhttp3.Response;

public final class VitracciaAudioCache implements AutoCloseable {
    public static final int BLOCK_SIZE = 256 * 1024;
    public static final long DEFAULT_QUOTA = 256L * 1024 * 1024;
    /** Further ranges allowed to complete one short block: enough for 16 KiB parts, never an unbounded loop. */
    private static final int MAX_FOLLOW_UPS = 16;
    private static final Pattern RANGE = Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)");
    private final File directory;
    private final long quota;
    private final StreamingClient client;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile boolean closed;
    private Prediction prediction;

    private static final class Prediction {
        final String reference;
        volatile boolean cancelled;
        volatile Call call;
        Future<?> future;
        Prediction(String ref) {reference = ref;}
        void observe(Call next) {call = next; if (cancelled) {next.cancel();}}
        void cancel() {cancelled = true; if (call != null) {call.cancel();} if (future != null) {future.cancel(true);}}
    }

    public VitracciaAudioCache(File directory, long quota, StreamingClient client) throws IOException {
        this.directory = directory;
        this.quota = Math.max(BLOCK_SIZE * 2L, quota);
        this.client = client;
        if (!directory.isDirectory() && !directory.mkdirs()) {throw new IOException("Cache streaming non disponibile.");}
    }

    private File file(String reference, long block) {
        String key = Long.toUnsignedString(VitracciaSong.id(VitracciaSong.profile(reference), VitracciaSong.track(reference)), 16);
        return new File(directory, key + "." + (block == -1 ? "size" : block == -2 ? "cover" : block));
    }
    public synchronized File coverFile(String ref) {return file(ref, -2);}
    public void putCover(String ref, byte[] bytes) throws IOException {put(ref, -2, bytes);}
    private synchronized byte[] cached(String ref, long block) throws IOException {
        if (closed) {throw new IOException("Cache streaming chiusa.");}
        File f = file(ref, block);
        if (!f.isFile()) {return null;}
        if (f.length() > BLOCK_SIZE) {Files.delete(f.toPath()); return null;}
        byte[] bytes = Files.readAllBytes(f.toPath());
        f.setLastModified(System.currentTimeMillis());
        return bytes;
    }
    private synchronized void put(String ref, long block, byte[] bytes) throws IOException {
        if (closed) {throw new IOException("Cache streaming chiusa.");}
        File destination = file(ref, block);
        File temp = File.createTempFile("block-", ".tmp", directory);
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {out.write(bytes);}
            Files.move(temp.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            File[] files = directory.listFiles();
            if (files == null) {return;}
            long total = Arrays.stream(files).mapToLong(File::length).sum();
            Arrays.sort(files, Comparator.comparingLong(File::lastModified));
            for (File old : files) {
                if (total <= quota) {break;}
                long length = old.length();
                if (old.delete()) {total -= length;}
            }
        } finally {if (temp.exists()) {temp.delete();}}
    }
    public long size(String ref) throws IOException {
        byte[] bytes = cached(ref, -1);
        if (bytes == null) {return -1;}
        try {return Long.parseLong(new String(bytes, StandardCharsets.US_ASCII));}
        catch (NumberFormatException invalid) {return -1;}
    }
    private void size(String ref, long value) throws IOException {
        if (value >= 0) {put(ref, -1, Long.toString(value).getBytes(StandardCharsets.US_ASCII));}
    }
    static byte[] readAtMost(InputStream stream, int maximum) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(Math.min(maximum, BLOCK_SIZE));
        byte[] buffer = new byte[Math.min(maximum, 16 * 1024)];
        while (bytes.size() < maximum) {
            int n = stream.read(buffer, 0, Math.min(buffer.length, maximum - bytes.size()));
            if (n < 0) {break;}
            if (n > 0) {bytes.write(buffer, 0, n);}
        }
        return bytes.toByteArray();
    }
    private static void binary(Response response) throws IOException {
        String type = response.header("Content-Type", "").toLowerCase(java.util.Locale.ROOT);
        // Error documents may come with HTTP 200 as XML (application/xml, problem+xml, xhtml+xml) or JSON. Audio types,
        // application/octet-stream and a missing type never contain these words; Subsonic parses its errors before.
        if (response.body() == null || type.startsWith("text/") || type.contains("json") || type.contains("xml")) {
            throw new IOException("Il servizio non ha restituito un flusso audio.");
        }
    }
    private byte[] fetch(String ref, long block, Consumer<Call> observe) throws IOException {
        long start = block * BLOCK_SIZE;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        // A server may answer a Range with fewer bytes than asked. A short block reads as the end of the audio,
        // so a short, non-final 206 is completed with further ranges before the block is published.
        int followUps = 0;
        while (fetchPart(ref, start + bytes.size(), start + BLOCK_SIZE - 1, bytes, observe)) {
            if (++followUps > MAX_FOLLOW_UPS) {throw new IOException("Flusso audio incompleto.");}
        }
        byte[] result = bytes.toByteArray();
        if (result.length > 0) {put(ref, block, result);}
        return result;
    }
    /** Appends the bytes from {@code from}; true when a short, non-final 206 leaves the rest up to {@code end} to fetch. */
    private boolean fetchPart(String ref, long from, long end, ByteArrayOutputStream into, Consumer<Call> observe) throws IOException {
        int wanted = (int) (end - from + 1);
        try (Response response = client.stream(VitracciaSong.track(ref), "bytes=" + from + "-" + end, observe)) {
            binary(response);
            InputStream input = response.body().byteStream();
            long expected = -1, total = -1;
            if (response.code() == 206) {
                Matcher range = RANGE.matcher(response.header("Content-Range", ""));
                if (!range.matches()) {throw new IOException("Range audio non valido.");}
                long first = Long.parseLong(range.group(1)), last = Long.parseLong(range.group(2));
                total = Long.parseLong(range.group(3));
                expected = last - first + 1;
                if (first != from || expected < 1 || expected > wanted || last >= total) {
                    throw new IOException("Range audio non corrispondente alla richiesta.");
                }
                size(ref, total);
            } else {
                // A server may ignore Range. Keep memory bounded and skip, never pretend these are offset bytes.
                size(ref, response.body().contentLength());
                long remaining = from;
                byte[] discard = new byte[16 * 1024];
                while (remaining > 0) {
                    int n = input.read(discard, 0, (int) Math.min(discard.length, remaining));
                    if (n < 0) {return false;}
                    remaining -= n;
                }
            }
            byte[] bytes = readAtMost(input, wanted);
            if (expected >= 0 && bytes.length != expected) {throw new IOException("Flusso audio incompleto.");}
            if (response.code() == 200 && response.body().contentLength() < 0 && bytes.length < wanted) {size(ref, from + bytes.length);}
            into.write(bytes, 0, bytes.length);
            return response.code() == 206 && bytes.length < wanted && from + bytes.length < total;
        } catch (StreamingException error) {
            if (error.status == 416 && from > 0 && size(ref) < 0) {return false;}
            throw error;
        }
    }
    public int read(String ref, long position, byte[] buffer, int offset, int count) throws IOException {
        return read(ref, position, buffer, offset, count, true);
    }
    public int read(String ref, long position, byte[] buffer, int offset, int count, boolean networkAllowed) throws IOException {
        return read(ref, position, buffer, offset, count, networkAllowed, null);
    }
    public int read(String ref, long position, byte[] buffer, int offset, int count, boolean networkAllowed, Consumer<Call> observe) throws IOException {
        if (position < 0 || count < 0 || offset < 0 || offset > buffer.length - count) {throw new IOException("Posizione audio non valida.");}
        if (count == 0) {return 0;}
        long length = size(ref);
        if (length >= 0 && position >= length) {return -1;}
        long block = position / BLOCK_SIZE;
        byte[] bytes = cached(ref, block);
        if (bytes == null) {
            if (!networkAllowed) {throw new IOException("Il blocco audio non è più in cache.");}
            bytes = fetch(ref, block, observe);
        }
        int within = (int) (position % BLOCK_SIZE);
        if (within >= bytes.length) {return -1;}
        int actual = Math.min(count, bytes.length - within);
        System.arraycopy(bytes, within, buffer, offset, actual);
        return actual;
    }
    public synchronized boolean complete(String ref) throws IOException {
        long length = size(ref);
        if (length <= 0) {return false;}
        for (long block = 0; block * BLOCK_SIZE < length; block++) {
            if (file(ref, block).length() != Math.min(BLOCK_SIZE, length - block * BLOCK_SIZE)) {return false;}
        }
        return true;
    }

    public synchronized void predict(String next) {
        if (closed || prediction != null && prediction.reference.equals(next)) {return;}
        if (prediction != null) {prediction.cancel(); prediction = null;}
        if (next == null) {return;}
        Prediction job = new Prediction(next);
        prediction = job;
        job.future = worker.submit(() -> {
            try {prefetch(job);}
            catch (IOException ignored) { /* Prediction never interrupts current playback; demand reads retry. */ }
        });
    }
    private void prefetch(Prediction job) throws IOException {
        if (complete(job.reference) || job.cancelled) {return;}
        try (Response response = client.stream(VitracciaSong.track(job.reference), null, job::observe)) {
            binary(response);
            if (response.code() != 200) {throw new IOException("Risposta audio inattesa.");}
            long total = response.body().contentLength();
            size(job.reference, total);
            InputStream input = response.body().byteStream();
            long read = 0;
            for (long block = 0; !job.cancelled && !closed && read + BLOCK_SIZE <= quota / 2; block++) {
                byte[] bytes = readAtMost(input, BLOCK_SIZE);
                read += bytes.length;
                if (job.cancelled || closed) {return;}
                if (bytes.length < BLOCK_SIZE && total >= 0 && read != total) {throw new IOException("Audio precaricato incompleto.");}
                synchronized (this) {
                    if (job.cancelled || closed) {return;}
                    if (bytes.length > 0) {put(job.reference, block, bytes);}
                }
                if (bytes.length < BLOCK_SIZE) {if (total < 0) {size(job.reference, read);} return;}
            }
            if (!job.cancelled && !closed && total < 0 && input.read() < 0) {size(job.reference, read);}
        }
    }
    public synchronized void clear() throws IOException {
        predict(null);
        File[] files = directory.listFiles();
        if (files != null) {for (File file : files) {Files.deleteIfExists(file.toPath());}}
    }
    @Override public synchronized void close() {
        predict(null); closed = true; worker.shutdownNow();
    }
}
