package dev.bobbyboss.core.progress;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/** YAML state on disk, replaced atomically. Callers serialise on the main thread, write anywhere. */
public final class StateFile {
    private final Path path;
    private long written = -1;

    public StateFile(Path path) {
        this.path = path;
    }

    public static String serialise(ProgressState state) {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        return new Yaml(options).dump(state.toMap());
    }

    public ProgressState load() throws IOException {
        if (!Files.exists(path)) return new ProgressState();
        Object data = new Yaml(new SafeConstructor(new LoaderOptions()))
                .load(Files.readString(path, StandardCharsets.UTF_8));
        if (!(data instanceof Map<?, ?> map)) throw new IOException("state file is not a mapping: " + path);
        return ProgressState.fromMap(map);
    }

    /** sequence orders concurrent writers so an older snapshot never overwrites a newer one. */
    public synchronized void write(String yaml, long sequence) {
        if (sequence <= written) return;
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(tmp, yaml, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            written = sequence;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
