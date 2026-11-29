package metopa.publication.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface PageRepository
        extends JpaRepository<Page, UUID> {

    boolean existsByInstallmentIdAndNumber(
            UUID installmentId,
            int number
    );

    boolean existsByInstallmentId(
            UUID installmentId
    );

    List<Page> findByInstallmentIdOrderByNumberAsc(
            UUID installmentId
    );

    @Query("""
        SELECT p.storageKey
        FROM Page p
        """)
    List<String> findReferencedPageStorageKeys();
}
