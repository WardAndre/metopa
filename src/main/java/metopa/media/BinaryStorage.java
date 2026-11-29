package metopa.media;

import java.util.UUID;
import java.util.List;

public interface BinaryStorage {

    List<String> listKeys();

    String store(
            String namespace,
            UUID ownerId,
            byte[] content
    );

    byte[] read(String storageKey);

    void delete(String storageKey);
}
