package com.archivist.reference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.archivist.common.ValidationFailedException;
import com.archivist.document.DocumentRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReferenceSyncServiceTest {

    @Mock private DocumentReferenceRepository references;
    @Mock private DocumentRepository documents;

    @Captor private ArgumentCaptor<DocumentReference> savedCaptor;
    @Captor private ArgumentCaptor<List<DocumentReference>> deletedCaptor;
    @Captor private ArgumentCaptor<Collection<UUID>> idsCaptor;

    private ReferenceSyncService service;

    private final UUID projectId = UUID.randomUUID();
    private final UUID sourceId = UUID.randomUUID();
    private final UUID arjun = UUID.randomUUID();
    private final UUID city = UUID.randomUUID();
    private final UUID blade = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ReferenceSyncService(new ReferenceExtractor(), references, documents);
    }

    @Test
    void createsRowsForNewMentions() {
        when(documents.findExistingIds(eq(projectId), anyCollection()))
                .thenReturn(List.of(arjun, city));

        service.sync(projectId, sourceId, null, contentMentioning(arjun, arjun, city));

        verify(references, times(2)).save(savedCaptor.capture());
        Map<UUID, Integer> saved = new HashMap<>();
        for (DocumentReference row : savedCaptor.getAllValues()) {
            saved.put(row.getTargetDocumentId(), row.getMentionCount());
        }
        assertEquals(Map.of(arjun, 2, city, 1), saved);
    }

    @Test
    void updatesTheCountWhenItChanged() {
        DocumentReference row = row(arjun, 1);
        when(references.findAllBySourceDocumentId(sourceId)).thenReturn(List.of(row));
        when(documents.findExistingIds(eq(projectId), anyCollection()))
                .thenReturn(List.of(arjun));

        service.sync(projectId, sourceId,
                contentMentioning(arjun), contentMentioning(arjun, arjun));

        assertEquals(2, row.getMentionCount());
        verify(references, never()).save(any(DocumentReference.class));
        verify(references, never()).deleteAll(any());
    }

    @Test
    void deletesRowsWhoseMentionsDisappeared() {
        DocumentReference keep = row(arjun, 1);
        DocumentReference gone = row(city, 1);
        when(references.findAllBySourceDocumentId(sourceId)).thenReturn(List.of(keep, gone));
        when(documents.findExistingIds(eq(projectId), anyCollection()))
                .thenReturn(List.of(arjun));

        service.sync(projectId, sourceId,
                contentMentioning(arjun, city), contentMentioning(arjun));

        verify(references).deleteAll(deletedCaptor.capture());
        assertEquals(List.of(gone), deletedCaptor.getValue());
    }

    @Test
    void rejectsANewMentionOfAMissingDocument() {
        when(documents.findExistingIds(eq(projectId), anyCollection())).thenReturn(List.of());

        ValidationFailedException error = assertThrows(ValidationFailedException.class,
                () -> service.sync(projectId, sourceId, null, contentMentioning(arjun)));

        assertTrue(error.getMessage().contains(arjun.toString()));
        verify(references, never()).save(any(DocumentReference.class));
    }

    @Test
    void toleratesAnOldMentionWhoseTargetIsGone() {
        when(documents.findExistingIds(eq(projectId), anyCollection())).thenReturn(List.of());

        service.sync(projectId, sourceId,
                contentMentioning(arjun), contentMentioning(arjun));

        verify(references, never()).save(any(DocumentReference.class));
    }

    @Test
    void rejectsOnlyTheNewDeadMentionNotTheOldOne() {
        when(documents.findExistingIds(eq(projectId), anyCollection())).thenReturn(List.of());

        ValidationFailedException error = assertThrows(ValidationFailedException.class,
                () -> service.sync(projectId, sourceId,
                        contentMentioning(arjun), contentMentioning(arjun, blade)));

        assertTrue(error.getMessage().contains(blade.toString()));
        assertFalse(error.getMessage().contains(arjun.toString()));
    }

    @Test
    void ignoresMentionsOfTheDocumentItself() {
        when(documents.findExistingIds(eq(projectId), anyCollection()))
                .thenReturn(List.of(arjun));

        service.sync(projectId, sourceId, null, contentMentioning(sourceId, arjun));

        verify(documents).findExistingIds(eq(projectId), idsCaptor.capture());
        assertEquals(List.of(arjun), new ArrayList<>(idsCaptor.getValue()));
        verify(references, times(1)).save(any(DocumentReference.class));
    }

    @Test
    void doesNothingWhenThereAreNoMentionsAndNoRows() {
        service.sync(projectId, sourceId, null, contentMentioning());

        verifyNoInteractions(documents);
        verify(references, never()).save(any(DocumentReference.class));
        verify(references, never()).deleteAll(any());
    }

    @Test
    void treatsUnreadableOldContentAsHavingNoMentions() {
        Map<String, Object> broken = Map.of("type", "doc",
                "content", List.of(Map.of("type", "reference")));
        when(documents.findExistingIds(eq(projectId), anyCollection()))
                .thenReturn(List.of(arjun));

        service.sync(projectId, sourceId, broken, contentMentioning(arjun));

        verify(references).save(any(DocumentReference.class));
    }

    @Test
    void removesAllRowsWhenAllMentionsAreGone() {
        DocumentReference existing = row(arjun, 2);
        when(references.findAllBySourceDocumentId(sourceId)).thenReturn(List.of(existing));

        service.sync(projectId, sourceId,
                contentMentioning(arjun, arjun), contentMentioning());

        verify(references).deleteAll(deletedCaptor.capture());
        assertEquals(List.of(existing), deletedCaptor.getValue());
        verifyNoInteractions(documents);
    }

    // ---------- helpers ----------

    private DocumentReference row(UUID target, int count) {
        return new DocumentReference(projectId, sourceId, target, ReferenceKind.MENTION, count);
    }

    private static Map<String, Object> contentMentioning(UUID... targets) {
        List<Object> inline = new ArrayList<>();
        for (UUID target : targets) {
            inline.add(Map.of("type", "reference",
                    "attrs", Map.of("targetId", target.toString(), "label", "x")));
        }
        return Map.of("type", "doc",
                "content", List.of(Map.of("type", "paragraph", "content", inline)));
    }
}