package metopa.media.internal;

import metopa.media.BinaryStorage;
import metopa.media.BinaryStorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Component
class LocalBinaryStorage
        implements BinaryStorage {

    private static final String UUID_PATTERN =
            "[0-9a-f]{8}-"
                    + "[0-9a-f]{4}-"
                    + "[0-9a-f]{4}-"
                    + "[0-9a-f]{4}-"
                    + "[0-9a-f]{12}";

    private static final Pattern STORAGE_KEY_PATTERN =
            Pattern.compile(
                    "(?:covers|installments)/"
                            + UUID_PATTERN
                            + "/"
                            + UUID_PATTERN
            );

    private static final int STORAGE_KEY_DEPTH = 3;

    private final Path root;

    LocalBinaryStorage(
            @Value("${metopa.storage.root:storage}")
            String root
    ) {
        this.root = Path.of(root)
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public String store(
            String namespace,
            UUID ownerId,
            byte[] content
    ) {
        String storageKey =
                namespace
                        + "/"
                        + ownerId
                        + "/"
                        + UUID.randomUUID();

        Path target =
                resolve(storageKey);

        try {
            Files.createDirectories(
                    target.getParent()
            );

            Files.write(
                    target,
                    content,
                    StandardOpenOption.CREATE_NEW
            );

            return storageKey;

        } catch (IOException exception) {
            throw new BinaryStorageException(
                    "Failed to store binary content.",
                    exception
            );
        }
    }

    @Override
    public byte[] read(String storageKey) {
        Path target =
                resolve(storageKey);

        try {
            return Files.readAllBytes(target);

        } catch (IOException exception) {
            throw new BinaryStorageException(
                    "Failed to read binary content.",
                    exception
            );
        }
    }

    @Override
    public void delete(String storageKey) {
        Path target =
                resolve(storageKey);

        try {
            Files.deleteIfExists(target);

        } catch (IOException exception) {
            throw new BinaryStorageException(
                    "Failed to delete binary content.",
                    exception
            );
        }
    }

    @Override
    public List<String> listKeys() {
        validatePathComponent(root, true);

        if (Files.notExists(
                root,
                LinkOption.NOFOLLOW_LINKS
        )) {
            return List.of();
        }

        try (Stream<Path> paths = Files.find(
                root,
                STORAGE_KEY_DEPTH,
                (path, attributes) ->
                        attributes.isRegularFile()
                                && isManagedFile(path)
        )) {
            return paths
                    .map(path ->
                            root.relativize(path)
                                    .toString()
                                    .replace('\\', '/')
                    )
                    .sorted()
                    .toList();

        } catch (IOException | UncheckedIOException exception) {
            throw new BinaryStorageException(
                    "Failed to list binary content.",
                    exception
            );
        }
    }

    private boolean isManagedKey(String storageKey) {
        return storageKey != null
                && STORAGE_KEY_PATTERN
                .matcher(storageKey)
                .matches();
    }

    private boolean isManagedFile(Path file) {
        Path relative = root.relativize(file);

        if (relative.getNameCount() != STORAGE_KEY_DEPTH) {
            return false;
        }

        String storageKey =
                String.join(
                        "/",
                        relative.getName(0).toString(),
                        relative.getName(1).toString(),
                        relative.getName(2).toString()
                );

        return isManagedKey(storageKey);
    }

    private Path resolve(String storageKey) {
        if (!isManagedKey(storageKey)) {
            throw new IllegalArgumentException(
                    "Invalid storage key."
            );
        }

        Path target =
                root.resolve(storageKey)
                        .normalize();

        if (!target.startsWith(root)) {
            throw new IllegalArgumentException(
                    "Invalid storage key."
            );
        }

        validateStoragePath(target);

        return target;
    }

    private void validateStoragePath(Path target) {
        validatePathComponent(root, true);

        Path current = root;

        for (Path component : root.relativize(target)) {
            current = current.resolve(component);

            boolean directoryExpected =
                    !current.equals(target);

            validatePathComponent(
                    current,
                    directoryExpected
            );
        }
    }

    private void validatePathComponent(
            Path path,
            boolean directoryExpected
    ) {
        try {
            BasicFileAttributes attributes =
                    Files.readAttributes(
                            path,
                            BasicFileAttributes.class,
                            LinkOption.NOFOLLOW_LINKS
                    );

            if (attributes.isSymbolicLink()) {
                throw new IllegalArgumentException(
                        "Symbolic links are not allowed "
                                + "in storage paths."
                );
            }

            if (directoryExpected
                    && !attributes.isDirectory()) {
                throw new IllegalArgumentException(
                        "Storage path must be a directory."
                );
            }

            if (!directoryExpected
                    && !attributes.isRegularFile()) {
                throw new IllegalArgumentException(
                        "Storage target must be a regular file."
                );
            }

        } catch (NoSuchFileException exception) {
            // Missing paths are allowed because new files
            // and directories may still need to be created.

        } catch (IOException exception) {
            throw new BinaryStorageException(
                    "Failed to validate storage path.",
                    exception
            );
        }
    }
}
