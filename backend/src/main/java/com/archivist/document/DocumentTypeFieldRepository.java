package com.archivist.document;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentTypeFieldRepository extends JpaRepository<DocumentTypeField, UUID> {
}