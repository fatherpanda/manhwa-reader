package com.fnthero.manhwa.service;

import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.models.Book;
import com.fnthero.manhwa.models.BookLibrary;
import com.fnthero.manhwa.repositories.BookLibraryRepositories;
import com.fnthero.manhwa.repositories.BookPageRepositories;
import com.fnthero.manhwa.repositories.BookReadRepositories;
import com.fnthero.manhwa.repositories.BookRepositories;
import com.fnthero.manhwa.repositories.BookStatusRepositories;
import com.fnthero.manhwa.repositories.BookTagRepositories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceFolderLibraryTest {

    @Mock BookRepositories bookRepositories;
    @Mock BookPageRepositories bookPageRepositories;
    @Mock BookReadRepositories bookReadRepositories;
    @Mock BookLibraryRepositories bookLibraryRepositories;
    @Mock BookTagRepositories bookTagRepositories;
    @Mock BookStatusRepositories bookStatusRepositories;
    @Mock BookGroupService bookGroupService;
    @Mock ZipService zipService;
    @Mock MemberService memberService;
    @Mock SimpMessagingTemplate messagingTemplate;

    @InjectMocks BookService bookService;

    @Test
    void folderLibraryGroupsArchivesInNaturalFilenameOrder(@TempDir Path libraryRoot) throws Exception {
        Path series = Files.createDirectory(libraryRoot.resolve("작품A"));
        Files.write(series.resolve("작품A 10권.zip"), new byte[] { 10 });
        Files.write(series.resolve("작품A 2권.zip"), new byte[] { 2 });
        Files.write(series.resolve("작품A 1권.zip"), new byte[] { 1 });

        when(bookRepositories.findByLibIdx(7)).thenReturn(new java.util.ArrayList<BookDTO>());
        when(bookRepositories.existsByBookcode(anyString())).thenReturn(false);
        when(bookRepositories.findByMD5(anyString())).thenReturn(List.of());
        when(bookRepositories.findByLibIdxAndFileFolderAndFilename(anyInt(), anyString(), anyString()))
                .thenReturn(java.util.Optional.empty());
        when(bookRepositories.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookLibrary library = new BookLibrary();
        library.setIdx(7);
        library.setName("폴더 라이브러리");
        library.setPath(libraryRoot.toString());
        library.setType(BookLibrary.TYPE_FOLDER);

        bookService.processFiles(library);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> orderedCodes = ArgumentCaptor.forClass(List.class);
        verify(bookGroupService).synchronizeFolderGroup(org.mockito.ArgumentMatchers.eq("작품A"),
                orderedCodes.capture());
        verify(bookGroupService, never()).getOrCreateGroup(anyString(), anyString());

        ArgumentCaptor<Book> savedBooks = ArgumentCaptor.forClass(Book.class);
        verify(bookRepositories, org.mockito.Mockito.times(3)).save(savedBooks.capture());
        Map<String, String> filenameByCode = new HashMap<>();
        savedBooks.getAllValues().forEach(book -> filenameByCode.put(book.getBookcode(), book.getFilename()));

        assertThat(orderedCodes.getValue().stream().map(filenameByCode::get))
                .containsExactly("작품A 1권.zip", "작품A 2권.zip", "작품A 10권.zip");
        assertThat(savedBooks.getAllValues()).allMatch(book -> book.getFileType() == 0);
    }

    @Test
    void selectedLibraryReloadDoesNotScanEveryLibrary(@TempDir Path libraryRoot) {
        BookLibrary selectedLibrary = new BookLibrary();
        selectedLibrary.setIdx(7);
        selectedLibrary.setName("선택 서재");
        selectedLibrary.setPath(libraryRoot.toString());
        when(bookLibraryRepositories.findById(7)).thenReturn(Optional.of(selectedLibrary));
        when(bookRepositories.findByLibIdx(7)).thenReturn(new java.util.ArrayList<>());
        when(bookRepositories.findByLibIdxIn(List.of(7))).thenReturn(List.of());
        when(bookRepositories.findByLibIdxInAndTagGen(List.of(7), 0)).thenReturn(List.of());

        bookService.starter(7);

        verify(bookLibraryRepositories).findById(7);
        verify(bookLibraryRepositories, never()).findAll();
        verify(bookRepositories).findByLibIdx(7);
    }
}
