package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.BookPage;
import com.fnthero.manhwa.models.id.BookPageId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface BookPageRepositories extends JpaRepository<BookPage, BookPageId>, BookPageRepositoriesCustom
{
    public List<BookPage> findByBookcode(String bookCode);

    @Transactional
    public void deleteByBookcode(String bookCode);
}
