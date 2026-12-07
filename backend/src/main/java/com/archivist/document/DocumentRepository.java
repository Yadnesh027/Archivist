package com.archivist.document;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findAllByProjectIdOrderByUpdatedAtDesc(UUID projectId);

    Optional<Document> findByIdAndProjectId(UUID id, UUID projectId);
}