package com.fnthero.manhwa.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fnthero.manhwa.models.id.BookReadId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BookRead {
    @Id
    private BookReadId bookReadId;

    private int page;
    private int pageSize;

    private boolean firstEven;
    private String readDirection;
    private String pageEffect;
}
