package com.archivist.document.type;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentTypeFieldRepository extends JpaRepository<DocumentTypeField, UUID> {
}