package com.fnthero.manhwa.models;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Data
@Entity
public class BookGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int groupIdx;
    private String name;
    private String description;

    @CreationTimestamp
    private LocalDateTime createDate;

    @UpdateTimestamp
    private LocalDateTime modifyDate;

    private Long lastFileModifyDate;
}
