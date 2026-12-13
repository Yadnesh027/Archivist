package com.archivist.reference;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentReferenceRepository extends JpaRepository<DocumentReference, UUID> {

    List<DocumentReference> findAllBySourceDocumentId(UUID sourceDocumentId);

    // What does this document mention?
    @Query("""
            select new com.archivist.reference.LinkedDocumentResponse(
                d.id, d.title, t.id, t.name, t.systemKey, r.mentionCount)
            from DocumentReference r
            join Document d on d.id = r.targetDocumentId
            join d.documentType t
            where r.sourceDocumentId = :documentId and r.kind = :kind
            order by t.sortOrder, lower(d.title)
            """)
    List<LinkedDocumentResponse> findOutgoing(@Param("documentId") UUID documentId,
                                              @Param("kind") ReferenceKind kind);

    // Who mentions this document? 
    @Query("""
            select new com.archivist.reference.LinkedDocumentResponse(
                d.id, d.title, t.id, t.name, t.systemKey, r.mentionCount)
            from DocumentReference r
            join Document d on d.id = r.sourceDocumentId
            join d.documentType t
            where r.targetDocumentId = :documentId and r.kind = :kind
            order by t.sortOrder, lower(d.title)
            """)
    List<LinkedDocumentResponse> findIncoming(@Param("documentId") UUID documentId,
                                              @Param("kind") ReferenceKind kind);
}