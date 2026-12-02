package com.fnthero.manhwa.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fnthero.manhwa.dto.BookDTO;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.ColumnDefault;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(name = "book", indexes = {
        @Index(name = "idx_book_lib_folder", columnList = "libIdx, fileFolder"),
        @Index(name = "idx_book_group", columnList = "groupIdx, seq"),
        @Index(name = "idx_book_bookcode", columnList = "bookcode"),
        @Index(name = "idx_book_filename", columnList = "filename"),
        @Index(name = "idx_book_create_time", columnList = "fileCreateTime"),
        @Index(name = "idx_book_is_grouped", columnList = "isGrouped")
})
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int idx;
    private int libIdx;
    private int groupIdx;
    @ColumnDefault("0")
    private int seq;
    @ColumnDefault("false")
    private boolean isGrouped;
    @Version
    private int version;
    @Column(length = 15)
    private String bookcode;
    private String bookSubject;
    private String filename;
    private long filesize;
    private String fileMime;
    @Transient
    private String filepath;
    private String fileFolder;
    private long last_modify_date;
    @ColumnDefault("0")
    private int totalPage;
    @ColumnDefault("0")
    private int mainPage;
    @Column(columnDefinition = "")
    private String MD5 = "";
    @ColumnDefault("0")
    private int fileType;
    private Date fileCreateTime;
    @ColumnDefault("0")
    private int tagGen;
    @ColumnDefault("0")
    private int view;

    @Transient
    private List<BookPage> bookPage;

    @Transient
    private BookRead bookRead;

    @Transient
    private List<BookTag> tags = new ArrayList<>();

    @Transient
    private BookStatus bookStatus;

    public BookDTO toDTO() {
        BookDTO dto = new BookDTO();
        dto.setIdx(idx);
        dto.setLibIdx(libIdx);
        dto.setGroupIdx(groupIdx);
        dto.setSeq(seq);
        dto.setGrouped(isGrouped);
        dto.setVersion(version);
        dto.setBookcode(bookcode);
        dto.setBookSubject(bookSubject);
        dto.setFilename(filename);
        dto.setFilesize(filesize);
        dto.setFileMime(fileMime);
        dto.setFilepath(filepath);
        dto.setFileFolder(fileFolder);
        dto.setLast_modify_date(last_modify_date);
        dto.setTotalPage(totalPage);
        dto.setMainPage(mainPage);
        dto.setMD5(MD5);
        dto.setFileType(fileType);
        dto.setFileCreateTime(fileCreateTime);
        dto.setTagGen(tagGen);
        dto.setView(view);
        dto.setBookPage(bookPage);
        dto.setBookRead(bookRead);
        dto.setTags(tags);
        dto.setBookStatus(bookStatus);
        return dto;
    }
}
