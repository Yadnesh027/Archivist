package com.archivist.document.type;

import com.archivist.project.Project;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectTemplateService {

    private final DocumentTypeRepository types;
    private final DocumentTypeFieldRepository fields;

    public ProjectTemplateService(DocumentTypeRepository types,
                                  DocumentTypeFieldRepository fields) {
        this.types = types;
        this.fields = fields;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createDefaultTypes(Project project) {
        int typeOrder = 0;
        for (DefaultTemplate.TypeSpec spec : DefaultTemplate.TYPES) {
            DocumentType type = types.save(new DocumentType(
                    project, spec.systemKey(), spec.name(), spec.hasContent(), typeOrder++));
            int fieldOrder = 0;
            for (DefaultTemplate.FieldSpec f : spec.fields()) {
                fields.save(new DocumentTypeField(
                        type, f.key(), f.label(), f.kind(), f.required(), f.options(),
                        fieldOrder++, f.previewOrder()));
            }
        }
    }
}