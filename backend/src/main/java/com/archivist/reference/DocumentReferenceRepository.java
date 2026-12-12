package com.archivist.reference;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentReferenceRepository extends JpaRepository<DocumentReference, UUID> {

    List<DocumentReference> findAllBySourceDocumentId(UUID sourceDocumentId);
}