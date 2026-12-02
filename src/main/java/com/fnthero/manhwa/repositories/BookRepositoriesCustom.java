package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.models.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BookRepositoriesCustom {
    public BookDTO findByBookcode(String bookcode);

    public List<BookDTO> findByLibIdx(int libIdx);

    public List<BookDTO> findByGroupIdxDTO(int groupIdx);

    public List<Book> getList();

    public List<Book> getNullMD5();

    public Page<BookDTO> getPage(Pageable pageable, int lib_idx, String path, String searchStr, List<String> tags,
            Long seed);

    public Page<Book> findByTags(int lib_idx, String path, String searchStr, List<String> tags, Pageable pageable);
}
