package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookRepositories extends JpaRepository<Book, Integer>, BookRepositoriesCustom {
    public List<Book> findByTagGen(int tagGen);

    public List<Book> findByLibIdxIn(List<Integer> libIdxs);

    public List<Book> findByLibIdxInAndTagGen(List<Integer> libIdxs, int tagGen);

    // public List<Book> findByFilepathAndFilesize(String filepath, long filesize);
    public List<Book> findByFileFolderOrderByFilename(String path);

    public Optional<Book> findByLibIdxAndFileFolderAndFilename(int libIdx, String fileFolder, String filename);

    public List<Book> findByLibIdxAndFileFolderOrderByFilename(int lib_idx, String path);

    public List<Book> findByGroupIdx(int groupIdx);

    public Book findByFilename(String filename);

    public Optional<Book> findBookByBookcode(String bookcode);

    public boolean existsByBookcode(String bookcode);

    public List<Book> findByBookcodeIn(List<String> bookcodes);

    public List<Book> findByMD5(String MD5);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update Book b set b.view = b.view + 1 where b.idx = :idx")
    @org.springframework.transaction.annotation.Transactional
    public void incrementViewCount(int idx);

}
