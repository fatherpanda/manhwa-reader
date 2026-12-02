package com.fnthero.manhwa.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class BookLibrary {
    public static final int TYPE_FILE = 0;
    public static final int TYPE_FOLDER = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int idx;
    private String name;

    @Column(unique = true)
    private String path;
    /**
     * 0: 파일형 - 각 압축 파일을 독립된 bookGroup으로 등록
     * 1: 폴더형 - 같은 폴더의 압축 파일을 하나의 bookGroup으로 등록
     */
    @Column(nullable = false)
    private int type = TYPE_FILE;

    @JsonIgnore
    public boolean isFolderType() {
        return type == TYPE_FOLDER;
    }

}
