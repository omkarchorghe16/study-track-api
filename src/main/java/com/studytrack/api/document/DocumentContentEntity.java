package com.studytrack.api.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The bytes of a document, apart so that listing documents never reads them. */
@Entity
@Table(name = "document_contents")
public class DocumentContentEntity {
    @Id
    @Column(name = "document_id")
    private Long documentId;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = 30_000_000)
    private byte[] content;

    protected DocumentContentEntity() {
    }

    public DocumentContentEntity(Long documentId, byte[] content) {
        this.documentId = documentId;
        this.content = content;
    }

    public byte[] getContent() {
        return content;
    }
}
