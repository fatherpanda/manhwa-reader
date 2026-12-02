package com.fnthero.manhwa.service;

import com.fnthero.manhwa.models.Book;
import com.fnthero.manhwa.models.BookGroup;
import com.fnthero.manhwa.repositories.BookGroupRepositories;
import com.fnthero.manhwa.repositories.BookRepositories;
import com.fnthero.manhwa.repositories.BookTagRepositories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookGroupServiceFolderSyncTest {

    @Mock BookGroupRepositories bookGroupRepositories;
    @Mock BookRepositories bookRepositories;
    @Mock BookTagRepositories bookTagRepositories;

    @InjectMocks BookGroupService bookGroupService;

    @Test
    void assignsOneGroupAndPersistsNaturalVolumeSequence() {
        Book volume10 = book("v10", "10권.zip");
        Book volume1 = book("v1", "1권.zip");
        Book volume2 = book("v2", "2권.zip");
        when(bookRepositories.findByBookcodeIn(List.of("v1", "v2", "v10")))
                .thenReturn(List.of(volume10, volume1, volume2));
        when(bookGroupRepositories.save(any(BookGroup.class))).thenAnswer(invocation -> {
            BookGroup group = invocation.getArgument(0);
            group.setGroupIdx(42);
            return group;
        });
        when(bookRepositories.findByGroupIdx(42)).thenReturn(List.of(volume1, volume2, volume10));

        bookGroupService.synchronizeFolderGroup("작품A", List.of("v1", "v2", "v10"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Book>> savedBooks = ArgumentCaptor.forClass(List.class);
        verify(bookRepositories).saveAll(savedBooks.capture());
        assertThat(savedBooks.getValue())
                .extracting(Book::getFilename, Book::getSeq, Book::getGroupIdx)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("1권.zip", 0, 42),
                        org.assertj.core.groups.Tuple.tuple("2권.zip", 1, 42),
                        org.assertj.core.groups.Tuple.tuple("10권.zip", 2, 42));
        assertThat(savedBooks.getValue()).allMatch(Book::isGrouped);
    }

    private Book book(String code, String filename) {
        Book book = new Book();
        book.setBookcode(code);
        book.setFilename(filename);
        book.setLibIdx(7);
        book.setFileFolder("/작품A/");
        return book;
    }
}
