package com.fnthero.manhwa.models;

import com.fnthero.manhwa.models.id.BookPageId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import lombok.Data;
import org.springframework.data.domain.Persistable;

@Entity
@Data
@IdClass(BookPageId.class)
public class BookPage implements Persistable<BookPageId> {
    @Id
    private String bookcode;
    @Id
    private int page;
    private String file_name;
    private long size;
    private int width;
    private int height;

    @Override
    public BookPageId getId() {
        return new BookPageId(bookcode, page);
    }

    @Override
    public boolean isNew() {
        // Always treat as update to force merge, or check if bookcode is null for new
        // Since this entity likely comes from DB or is constructed with ID, we want
        // merge behavior for updates
        // To force checking DB, we can return false, but standard is checking ID
        // nullity.
        // Here, we want to AVOID insert if it exists.
        // Returning FALSE makes Hibernate assume it's detached and do a
        // SELECT-before-UPDATE (merge).
        // If it finds it, it updates. If not, it inserts. This prevents duplicate key
        // error on insert.
        return false;
    }
}
