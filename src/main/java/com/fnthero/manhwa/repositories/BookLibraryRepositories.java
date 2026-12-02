package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.BookLibrary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookLibraryRepositories extends JpaRepository<BookLibrary, Integer>, BookLibraryRepositoriesCustom {
}
