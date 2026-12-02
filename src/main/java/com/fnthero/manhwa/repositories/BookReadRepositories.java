package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.BookRead;
import com.fnthero.manhwa.models.id.BookReadId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface BookReadRepositories extends JpaRepository<BookRead, BookReadId>, BookReadRepositoriesCustom {
    public BookRead findByBookReadId_BookCodeAndBookReadId_NvId(String bookCode, String nvId);

    public List<BookRead> findByBookReadId_NvId(String nvId);

    @Transactional
    @Modifying
    @Query(value = "MERGE INTO BOOK_READ (BOOK_CODE, NV_ID, FIRST_EVEN, PAGE, PAGE_EFFECT, PAGE_SIZE, READ_DIRECTION) "
            +
            "KEY (BOOK_CODE, NV_ID) " +
            "VALUES (:bookCode, :nvId, :firstEven, :page, :pageEffect, :pageSize, :readDirection)", nativeQuery = true)
    public void upsertPage(@Param("bookCode") String bookCode,
            @Param("nvId") String nvId,
            @Param("firstEven") boolean firstEven,
            @Param("page") int page,
            @Param("pageEffect") String pageEffect,
            @Param("pageSize") int pageSize,
            @Param("readDirection") String readDirection);

    @Transactional
    public void deleteByBookReadId_BookCode(String bookCode);

}
