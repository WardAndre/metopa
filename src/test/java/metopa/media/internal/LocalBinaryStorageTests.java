package metopa.media.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

class LocalBinaryStorageTests {

    @TempDir
    Path tempDir;

    @Test
    void shouldStoreAndReadBinaryContent() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        UUID ownerId = UUID.randomUUID();

        byte[] content =
                "binary-content".getBytes();

        String storageKey =
                storage.store(
                        "installments",
                        ownerId,
                        content
                );

        assertThat(storageKey)
                .startsWith(
                        "installments/"
                                + ownerId
                                + "/"
                );

        byte[] storedContent =
                storage.read(storageKey);

        assertThat(storedContent)
                .isEqualTo(content);
    }

    @Test
    void shouldRejectStorageKeyOutsideRoot() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        assertThatThrownBy(() ->
                storage.read(
                        "../outside-file"
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void shouldDeleteBinaryContent() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        UUID ownerId = UUID.randomUUID();

        String storageKey =
                storage.store(
                        "installments",
                        ownerId,
                        "binary-content".getBytes()
                );

        storage.delete(storageKey);

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                metopa.media.BinaryStorageException.class
        );
    }

    @Test
    void shouldRejectDeleteStorageKeyOutsideRoot() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        assertThatThrownBy(() ->
                storage.delete(
                        "../outside-file"
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void shouldListStoredBinaryFilesInDeterministicOrder() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        String pageKey =
                storage.store(
                        "installments",
                        UUID.randomUUID(),
                        "page-content".getBytes()
                );

        String coverKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        "cover-content".getBytes()
                );

        assertThat(storage.listKeys())
                .containsExactly(
                        coverKey,
                        pageKey
                );
    }

    @Test
    void shouldReturnEmptyInventoryWhenStorageRootDoesNotExist() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.resolve("empty-storage").toString()
                );

        assertThat(storage.listKeys())
                .isEmpty();
    }

    @Test
    void shouldIgnoreFilesOutsideManagedStorageStructure()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(tempDir.toString());

        String validKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        "valid-content".getBytes()
                );

        Files.writeString(
                tempDir.resolve("unrelated-file.txt"),
                "unrelated-content"
        );

        Path unknownNamespace =
                tempDir.resolve("unknown");

        Files.createDirectories(unknownNamespace);

        Files.writeString(
                unknownNamespace.resolve("file.txt"),
                "unrelated-content"
        );

        assertThat(storage.listKeys())
                .containsExactly(validKey);
    }

    @Test
    void shouldIgnoreSymbolicLinks()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(tempDir.toString());

        Path externalFile =
                tempDir.resolve("external-file");

        Files.writeString(
                externalFile,
                "external-content"
        );

        Path ownerDirectory =
                tempDir.resolve("covers")
                        .resolve(UUID.randomUUID().toString());

        Files.createDirectories(ownerDirectory);

        Path symbolicLink =
                ownerDirectory.resolve(
                        UUID.randomUUID().toString()
                );

        Files.createSymbolicLink(
                symbolicLink,
                externalFile
        );

        assertThat(storage.listKeys())
                .isEmpty();

        assertThat(Files.readString(externalFile))
                .isEqualTo("external-content");
    }

    @Test
    void shouldRejectReadThroughSymbolicLinkDirectory()
            throws IOException {

        Path storageRoot =
                tempDir.resolve("storage");

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        UUID ownerId = UUID.randomUUID();

        Path externalDirectory =
                createLinkedOwnerDirectory(
                        storageRoot,
                        ownerId
                );

        String fileName =
                UUID.randomUUID().toString();

        Path externalFile =
                externalDirectory.resolve(fileName);

        Files.writeString(
                externalFile,
                "external-content"
        );

        String storageKey =
                "covers/" + ownerId + "/" + fileName;

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(Files.readString(externalFile))
                .isEqualTo("external-content");
    }

    @Test
    void shouldRejectDeleteThroughSymbolicLinkDirectory()
            throws IOException {

        Path storageRoot =
                tempDir.resolve("storage");

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        UUID ownerId = UUID.randomUUID();

        Path externalDirectory =
                createLinkedOwnerDirectory(
                        storageRoot,
                        ownerId
                );

        String fileName =
                UUID.randomUUID().toString();

        Path externalFile =
                externalDirectory.resolve(fileName);

        Files.writeString(
                externalFile,
                "external-content"
        );

        String storageKey =
                "covers/" + ownerId + "/" + fileName;

        assertThatThrownBy(() ->
                storage.delete(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(externalFile)
                .exists();

        assertThat(Files.readString(externalFile))
                .isEqualTo("external-content");
    }

    @Test
    void shouldRejectStoreThroughSymbolicLinkDirectory()
            throws IOException {

        Path storageRoot =
                tempDir.resolve("storage");

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        UUID ownerId = UUID.randomUUID();

        Path externalDirectory =
                createLinkedOwnerDirectory(
                        storageRoot,
                        ownerId
                );

        assertThatThrownBy(() ->
                storage.store(
                        "covers",
                        ownerId,
                        "binary-content".getBytes()
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        try (var files = Files.list(externalDirectory)) {
            assertThat(files.toList())
                    .isEmpty();
        }
    }

    @Test
    void shouldRejectReadAndDeleteOfSymbolicLinkFile()
            throws IOException {

        Path storageRoot =
                tempDir.resolve("storage");

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        Path externalFile =
                tempDir.resolve("external-file");

        Files.writeString(
                externalFile,
                "external-content"
        );

        UUID ownerId = UUID.randomUUID();

        String storageKey =
                "covers/" + ownerId
                        + "/" + UUID.randomUUID();

        Path symbolicLink =
                storageRoot.resolve(storageKey);

        Files.createDirectories(
                symbolicLink.getParent()
        );

        Files.createSymbolicLink(
                symbolicLink,
                externalFile
        );

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.delete(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(Files.isSymbolicLink(symbolicLink))
                .isTrue();

        assertThat(Files.readString(externalFile))
                .isEqualTo("external-content");
    }

    @Test
    void shouldRejectStorageOperationsThroughSymbolicLinkRoot()
            throws IOException {

        Path externalDirectory =
                tempDir.resolve("external-storage");

        Files.createDirectories(externalDirectory);

        Path storageRoot =
                tempDir.resolve("storage");

        Files.createSymbolicLink(
                storageRoot,
                externalDirectory
        );

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        UUID ownerId = UUID.randomUUID();

        String storageKey =
                "covers/" + ownerId
                        + "/" + UUID.randomUUID();

        Path externalFile =
                externalDirectory.resolve(storageKey);

        Files.createDirectories(
                externalFile.getParent()
        );

        Files.writeString(
                externalFile,
                "external-content"
        );

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.delete(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.store(
                        "covers",
                        ownerId,
                        "new-content".getBytes()
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(Files.readString(externalFile))
                .isEqualTo("external-content");

        try (var files = Files.list(externalFile.getParent())) {
            assertThat(files.toList())
                    .containsExactly(externalFile);
        }
    }

    @Test
    void shouldRejectInventoryWhenStorageRootIsSymbolicLink()
            throws IOException {

        Path externalDirectory =
                tempDir.resolve("external-storage");

        Files.createDirectories(externalDirectory);

        Path storageRoot =
                tempDir.resolve("storage");

        Files.createSymbolicLink(
                storageRoot,
                externalDirectory
        );

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        assertThatThrownBy(() ->
                storage.listKeys()
        ).isInstanceOf(
                IllegalArgumentException.class
        );
    }

    @Test
    void shouldRejectInvalidStorageNamespace()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        UUID ownerId = UUID.randomUUID();

        byte[] content =
                "binary-content".getBytes();

        assertThatThrownBy(() ->
                storage.store(
                        "unknown",
                        ownerId,
                        content
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.store(
                        "covers/../covers",
                        ownerId,
                        content
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        try (var files = Files.list(tempDir)) {
            assertThat(files.toList())
                    .isEmpty();
        }
    }

    @Test
    void shouldRejectAbsoluteStorageKeys() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        byte[] content =
                "binary-content".getBytes();

        String storageKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        content
                );

        String absoluteKey =
                tempDir.resolve(storageKey)
                        .toAbsolutePath()
                        .toString();

        assertThatThrownBy(() ->
                storage.read(absoluteKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.delete(absoluteKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(storage.read(storageKey))
                .isEqualTo(content);
    }

    @Test
    void shouldRejectNonCanonicalStorageKeys() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        byte[] content =
                "binary-content".getBytes();

        String storageKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        content
                );

        List<String> invalidKeys =
                List.of(
                        storageKey.replace(
                                "covers/",
                                "covers/./"
                        ),
                        storageKey.replace(
                                "covers/",
                                "covers//"
                        ),
                        storageKey.replace(
                                "covers/",
                                "covers/../covers/"
                        ),
                        storageKey + "/"
                );

        for (String invalidKey : invalidKeys) {
            assertThatThrownBy(() ->
                    storage.read(invalidKey)
            ).isInstanceOf(
                    IllegalArgumentException.class
            );

            assertThatThrownBy(() ->
                    storage.delete(invalidKey)
            ).isInstanceOf(
                    IllegalArgumentException.class
            );
        }

        assertThat(storage.read(storageKey))
                .isEqualTo(content);
    }

    @Test
    void shouldIgnoreFilesWithNonCanonicalUuidKeys()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        String validKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        "valid-content".getBytes()
                );

        Path ownerDirectory =
                tempDir.resolve("covers")
                        .resolve(UUID.randomUUID().toString());

        Files.createDirectories(ownerDirectory);

        Path invalidFile =
                ownerDirectory.resolve(
                        "AAAAAAAA-BBBB-4CCC-8DDD-EEEEEEEEEEEE"
                );

        Files.writeString(
                invalidFile,
                "non-canonical-content"
        );

        assertThat(storage.listKeys())
                .containsExactly(validKey);

        assertThat(invalidFile)
                .exists();
    }

    @Test
    void shouldDeleteBinaryContentIdempotently() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        String storageKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        "binary-content".getBytes()
                );

        Path storedFile =
                tempDir.resolve(storageKey);

        assertThat(storedFile)
                .exists();

        storage.delete(storageKey);

        assertThat(storedFile)
                .doesNotExist();

        assertThatCode(() ->
                storage.delete(storageKey)
        ).doesNotThrowAnyException();

        assertThat(storedFile)
                .doesNotExist();

        assertThat(storage.listKeys())
                .isEmpty();
    }

    @Test
    void shouldIgnoreDeletionOfNonexistentBinaryContent() {
        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        String storageKey =
                "installments/"
                        + UUID.randomUUID()
                        + "/"
                        + UUID.randomUUID();

        assertThatCode(() ->
                storage.delete(storageKey)
        ).doesNotThrowAnyException();

        assertThat(tempDir.resolve(storageKey))
                .doesNotExist();

        assertThat(tempDir.resolve("installments"))
                .doesNotExist();

        assertThat(storage.listKeys())
                .isEmpty();
    }

    @Test
    void shouldIgnoreDeletionWhenStorageRootDoesNotExist() {
        Path storageRoot =
                tempDir.resolve("nonexistent-storage");

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        String storageKey =
                "covers/"
                        + UUID.randomUUID()
                        + "/"
                        + UUID.randomUUID();

        assertThat(storageRoot)
                .doesNotExist();

        assertThatCode(() ->
                storage.delete(storageKey)
        ).doesNotThrowAnyException();

        assertThat(storageRoot)
                .doesNotExist();

        assertThat(storage.listKeys())
                .isEmpty();
    }

    @Test
    void shouldRejectDeletionOfDirectory()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        String storageKey =
                "covers/"
                        + UUID.randomUUID()
                        + "/"
                        + UUID.randomUUID();

        Path directory =
                tempDir.resolve(storageKey);

        Files.createDirectories(directory);

        assertThat(directory)
                .isDirectory();

        assertThatThrownBy(() ->
                storage.delete(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(directory)
                .exists()
                .isDirectory();
    }

    @Test
    void shouldRejectReadingOfDirectory()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        String storageKey =
                "installments/"
                        + UUID.randomUUID()
                        + "/"
                        + UUID.randomUUID();

        Path directory =
                tempDir.resolve(storageKey);

        Files.createDirectories(directory);

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(directory)
                .exists()
                .isDirectory();
    }

    @Test
    void shouldRejectStorageOperationsWhenRootIsRegularFile()
            throws IOException {

        Path storageRoot =
                tempDir.resolve("storage");

        Files.writeString(
                storageRoot,
                "unexpected-content"
        );

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        UUID ownerId = UUID.randomUUID();

        String storageKey =
                "covers/" + ownerId
                        + "/" + UUID.randomUUID();

        assertThatThrownBy(() ->
                storage.store(
                        "covers",
                        ownerId,
                        "binary-content".getBytes()
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.delete(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.listKeys()
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(Files.readString(storageRoot))
                .isEqualTo("unexpected-content");
    }

    @Test
    void shouldRejectStorageOperationsWhenOwnerDirectoryIsRegularFile()
            throws IOException {

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        tempDir.toString()
                );

        UUID ownerId = UUID.randomUUID();

        Path namespaceDirectory =
                tempDir.resolve("covers");

        Files.createDirectories(namespaceDirectory);

        Path ownerPath =
                namespaceDirectory.resolve(
                        ownerId.toString()
                );

        Files.writeString(
                ownerPath,
                "unexpected-content"
        );

        String storageKey =
                "covers/" + ownerId
                        + "/" + UUID.randomUUID();

        assertThatThrownBy(() ->
                storage.store(
                        "covers",
                        ownerId,
                        "binary-content".getBytes()
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.read(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThatThrownBy(() ->
                storage.delete(storageKey)
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        assertThat(Files.readString(ownerPath))
                .isEqualTo("unexpected-content");

        assertThat(storage.listKeys())
                .isEmpty();
    }

    @Test
    void shouldIgnoreSymbolicLinkDirectoriesDuringInventory()
            throws IOException {

        Path storageRoot =
                tempDir.resolve("storage");

        LocalBinaryStorage storage =
                new LocalBinaryStorage(
                        storageRoot.toString()
                );

        String validKey =
                storage.store(
                        "covers",
                        UUID.randomUUID(),
                        "valid-content".getBytes()
                );

        UUID ownerId = UUID.randomUUID();

        Path externalDirectory =
                createLinkedOwnerDirectory(
                        storageRoot,
                        ownerId
                );

        Path externalFile =
                externalDirectory.resolve(
                        UUID.randomUUID().toString()
                );

        Files.writeString(
                externalFile,
                "external-content"
        );

        assertThat(storage.listKeys())
                .containsExactly(validKey);

        assertThat(Files.readString(externalFile))
                .isEqualTo("external-content");
    }

    private Path createLinkedOwnerDirectory(
            Path storageRoot,
            UUID ownerId
    ) throws IOException {

        Path externalDirectory =
                tempDir.resolve("external-directory");

        Files.createDirectories(externalDirectory);

        Path namespaceDirectory =
                storageRoot.resolve("covers");

        Files.createDirectories(namespaceDirectory);

        Path ownerDirectory =
                namespaceDirectory.resolve(
                        ownerId.toString()
                );

        Files.createSymbolicLink(
                ownerDirectory,
                externalDirectory
        );

        return externalDirectory;
    }
}
