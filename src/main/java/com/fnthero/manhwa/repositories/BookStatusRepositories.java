package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.BookStatus;
import com.fnthero.manhwa.models.id.BookStatusId;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookStatusRepositories extends JpaRepository<BookStatus, BookStatusId>, BookStatusRepositoriesCustom {
    @Transactional
    void deleteByBookStatusId_BookCode(String bookCode);
}
