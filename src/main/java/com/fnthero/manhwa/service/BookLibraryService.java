package com.fnthero.manhwa.service;

import com.fnthero.manhwa.models.BookLibrary;
import com.fnthero.manhwa.repositories.BookLibraryRepositories;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BookLibraryService {
    private final BookLibraryRepositories bookLibraryRepositories;

    public List<BookLibrary> list()
    {
        return bookLibraryRepositories.findAll();
    }

    public BookLibrary view(int idx)
    {
        Optional<BookLibrary> bookLibrary=bookLibraryRepositories.findById(idx);
        return bookLibrary.orElse(null);
    }

    public boolean save(BookLibrary bookLibrary) {
        try {
            bookLibraryRepositories.save(bookLibrary);
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }
}
