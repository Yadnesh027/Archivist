package com.archivist.document.type;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentTypeFieldRepository extends JpaRepository<DocumentTypeField, UUID> {

    @Query("""
            select f from DocumentTypeField f
            join fetch f.type t
            where t.project.id = :projectId
            order by f.sortOrder
            """)
    List<DocumentTypeField> findAllInProject(@Param("projectId") UUID projectId);

    List<DocumentTypeField> findAllByTypeIdOrderBySortOrderAsc(UUID typeId);
}