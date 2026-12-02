package com.fnthero.manhwa.models;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class BookTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String bookCode;
    private int groupIdx;
    private String tagName;
    private String tagValue;
    private int seq;
    private int version; // 0: 미이전, 1: 이전완료
}
