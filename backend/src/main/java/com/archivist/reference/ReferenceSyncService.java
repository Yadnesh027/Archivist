package com.archivist.reference;

import com.archivist.common.ValidationFailedException;
import com.archivist.document.DocumentRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferenceSyncService {

    private final ReferenceExtractor extractor;
    private final DocumentReferenceRepository references;
    private final DocumentRepository documents;

    public ReferenceSyncService(ReferenceExtractor extractor,
                                DocumentReferenceRepository references,
                                DocumentRepository documents) {
        this.extractor = extractor;
        this.references = references;
        this.documents = documents;
    }

    /**
     * Brings the stored references of one document in line with its new content.
     * New mentions must point at real documents of the same project; 
     * old dead mentions are tolerated (and simply not indexed).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void sync(UUID projectId, UUID sourceId,
                     Map<String, Object> oldContent, Map<String, Object> newContent) {

        Map<UUID, Integer> wanted = new LinkedHashMap<>(extractor.extract(newContent));
        wanted.remove(sourceId); // a document mentioning itself is ignored

        Set<UUID> previously = previousTargets(oldContent);
        Set<UUID> existing = findExisting(projectId, wanted.keySet());

        List<UUID> invalidNew = wanted.keySet().stream()
                .filter(id -> !previously.contains(id) && !existing.contains(id))
                .toList();
        if (!invalidNew.isEmpty()) {
            throw new ValidationFailedException(
                    "References point to documents that do not exist in this project: "
                            + invalidNew);
        }

        // Tolerated dead mentions are not indexed.
        wanted.keySet().removeIf(id -> !existing.contains(id));

        Map<UUID, DocumentReference> rows = new HashMap<>();
        for (DocumentReference row : references.findAllBySourceDocumentId(sourceId)) {
            rows.put(row.getTargetDocumentId(), row);
        }

        List<DocumentReference> toDelete = rows.values().stream()
                .filter(row -> !wanted.containsKey(row.getTargetDocumentId()))
                .toList();
        if (!toDelete.isEmpty()) {
            references.deleteAll(toDelete);
        }

        for (Map.Entry<UUID, Integer> entry : wanted.entrySet()) {
            DocumentReference row = rows.get(entry.getKey());
            if (row == null) {
                references.save(new DocumentReference(
                        projectId, sourceId, entry.getKey(), ReferenceKind.MENTION, entry.getValue()));
            } else if (row.getMentionCount() != entry.getValue()) {
                row.changeMentionCount(entry.getValue());
            }
        }
    }

    private Set<UUID> previousTargets(Map<String, Object> oldContent) {
        if (oldContent == null) {
            return Set.of();
        }
        try {
            return extractor.extract(oldContent).keySet();
        } catch (ValidationFailedException e) {
            // Content saved before references were validated: treat it as having none.
            return Set.of();
        }
    }

    private Set<UUID> findExisting(UUID projectId, Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(documents.findExistingIds(projectId, new ArrayList<>(ids)));
    }
}