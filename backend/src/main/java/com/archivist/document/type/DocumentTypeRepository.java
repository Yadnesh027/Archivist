package com.archivist.document.type;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentTypeRepository extends JpaRepository<DocumentType, UUID> {

    List<DocumentType> findAllByProjectIdOrderBySortOrderAsc(UUID projectId);

    Optional<DocumentType> findByIdAndProjectId(UUID id, UUID projectId);
}