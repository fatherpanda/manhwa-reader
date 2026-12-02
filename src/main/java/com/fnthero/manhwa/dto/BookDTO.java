package com.fnthero.manhwa.dto;

import com.fnthero.manhwa.models.*;
import lombok.Data;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

@Data
public class BookDTO {
    private int idx;
    private int libIdx;
    private int groupIdx;
    private boolean isGrouped;
    private int version;
    private String bookcode;
    private String bookSubject;
    private String filename;
    private long filesize;
    private String fileMime;
    private String filepath;
    private String fileFolder;
    private long last_modify_date;
    private int totalPage;
    private int mainPage;
    private String MD5 = "";
    private int fileType;
    private Date fileCreateTime;
    private int tagGen;
    private int view;
    private long groupCount;
    private int seq;

    private List<BookPage> bookPage;

    private BookRead bookRead;

    private List<BookTag> tags = new ArrayList<>();

    private BookStatus bookStatus;

    public Book toBook() {
        Book book = new Book();
        book.setIdx(idx);
        book.setLibIdx(libIdx);
        book.setGroupIdx(groupIdx);
        book.setGrouped(isGrouped);
        book.setVersion(version);
        book.setBookcode(bookcode);
        book.setBookSubject(bookSubject);
        book.setFilename(filename);
        book.setFilesize(filesize);
        book.setFileMime(fileMime);
        book.setFilepath(filepath);
        book.setFileFolder(fileFolder);
        book.setLast_modify_date(last_modify_date);
        book.setTotalPage(totalPage);
        book.setMainPage(mainPage);
        book.setMD5(MD5);
        book.setFileType(fileType);
        book.setFileCreateTime(fileCreateTime);
        book.setTagGen(tagGen);
        book.setView(view);
        book.setSeq(seq);
        return book;
    }
}
