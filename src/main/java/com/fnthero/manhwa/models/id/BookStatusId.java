package com.fnthero.manhwa.models.id;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Data;

import java.io.Serializable;

@Embeddable
@Data
public class BookStatusId implements Serializable {
    private @Column(name = "book_code") String bookCode;
    private @Column(name = "nv_id") String nvId;
}
