package com.archivist.document;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

        @Query("""
                        select d from Document d
                        join fetch d.documentType
                        join fetch d.project p
                        where d.id = :documentId and p.owner.id = :userId
                        """)
        Optional<Document> findOwned(@Param("documentId") UUID documentId,
                        @Param("userId") UUID userId);

        @Query("""
                        select new com.archivist.document.DocumentSummary(
                            d.id, d.documentType.id, d.title, d.updatedAt)
                        from Document d
                        where d.project.id = :projectId
                        order by d.updatedAt desc
                        """)
        List<DocumentSummary> findSummaries(@Param("projectId") UUID projectId);

        @Query("""
                        select new com.archivist.document.DocumentSummary(
                            d.id, d.documentType.id, d.title, d.updatedAt)
                        from Document d
                        where d.project.id = :projectId and d.documentType.id = :typeId
                        order by d.updatedAt desc
                        """)
        List<DocumentSummary> findSummariesByType(@Param("projectId") UUID projectId,
                        @Param("typeId") UUID typeId);

        @Query("""
                        select d.id from Document d
                        where d.project.id = :projectId and d.id in :ids
                        """)
        List<UUID> findExistingIds(@Param("projectId") UUID projectId,
                        @Param("ids") Collection<UUID> ids);
}