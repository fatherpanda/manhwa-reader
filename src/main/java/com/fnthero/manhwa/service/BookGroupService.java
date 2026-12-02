package com.fnthero.manhwa.service;

import com.fnthero.manhwa.models.Book;
import com.fnthero.manhwa.models.BookGroup;
import com.fnthero.manhwa.models.BookRead;
import com.fnthero.manhwa.models.BookTag;
import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.lib.SecurityUtils;
import com.fnthero.manhwa.repositories.BookGroupRepositories;
import com.fnthero.manhwa.repositories.BookReadRepositories;
import com.fnthero.manhwa.repositories.BookRepositories;
import com.fnthero.manhwa.repositories.BookTagRepositories;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookGroupService {

    private final BookGroupRepositories bookGroupRepositories;
    private final BookRepositories bookRepositories;
    private final BookTagRepositories bookTagRepositories;
    private final BookReadRepositories bookReadRepositories;

    @Transactional
    public BookGroup createGroup(String name, String description) {
        BookGroup group = new BookGroup();
        group.setName(name);
        group.setDescription(description);
        group = bookGroupRepositories.save(group);
        return group;
    }

    @Transactional
    public BookGroup getOrCreateGroup(String name, String description) {
        return bookGroupRepositories.findByName(name)
                .orElseGet(() -> createGroup(name, description));
    }

    @Transactional
    public void syncGroupDate(int groupIdx) {
        if (groupIdx == 0)
            return;
        List<Book> groupBooks = bookRepositories.findByGroupIdx(groupIdx);
        bookGroupRepositories.findById(groupIdx).ifPresent(group -> {
            long lastDate = groupBooks.stream()
                    .mapToLong(Book::getLast_modify_date)
                    .max()
                    .orElse(0L);
            group.setLastFileModifyDate(lastDate);
            bookGroupRepositories.save(group);
            log.info("Group {} date synced: {}", groupIdx, lastDate);
        });
    }

    @Transactional
    public void addGroupTag(int groupIdx, String tagName, String tagValue) {
        // 이미 해당 그룹에 동일한 태그가 있는지 확인 (version 1인 것 중)
        boolean exists = bookTagRepositories.findByGroupIdxAndVersion(groupIdx, 1).stream()
                .anyMatch(t -> t.getTagName().equals(tagName) && t.getTagValue().equals(tagValue));

        if (!exists) {
            BookTag newTag = new BookTag();
            newTag.setGroupIdx(groupIdx);
            newTag.setTagName(tagName);
            newTag.setTagValue(tagValue);
            newTag.setVersion(1);
            newTag.setSeq(0);
            bookTagRepositories.save(newTag);
            log.info("Added tag {} to group {}", tagValue, groupIdx);
        }
    }

    @Transactional
    public void removeGroupTag(int groupIdx, String tagValue) {
        bookTagRepositories.deleteByGroupIdxAndTagValue(groupIdx, tagValue);
        log.info("Removed tag {} from group {}", tagValue, groupIdx);
    }

    @Transactional
    public void addIndividualTag(String bookCode, String tagName, String tagValue) {
        if (!bookTagRepositories.existsByTagValueAndBookCode(tagValue, bookCode)) {
            BookTag bookTag = new BookTag();
            bookTag.setBookCode(bookCode);
            bookTag.setTagName(tagName);
            bookTag.setTagValue(tagValue);
            bookTag.setGroupIdx(0);
            bookTag.setVersion(0);
            bookTagRepositories.save(bookTag);
        }
    }

    @Transactional
    public void removeIndividualTag(String bookCode, String tagValue) {
        bookTagRepositories.deleteByBookCodeAndTagValue(bookCode, tagValue);
    }

    @Transactional
    public void addBookToGroup(int groupIdx, String bookCode) {
        Optional<Book> bookOpt = bookRepositories.findBookByBookcode(bookCode);
        bookOpt.ifPresent(book -> {
            int oldGroupIdx = book.getGroupIdx();

            if (oldGroupIdx != 0 && oldGroupIdx != groupIdx) {
                // 기존 다른 그룹에 속해 있다면 해당 그룹 멤버 전체를 새로운 그룹으로 병합
                List<Book> oldGroupBooks = bookRepositories.findByGroupIdx(oldGroupIdx);
                for (Book b : oldGroupBooks) {
                    b.setGroupIdx(groupIdx);
                    b.setGrouped(true);
                }
                if (oldGroupBooks != null && !oldGroupBooks.isEmpty()) {
                    bookRepositories.saveAll(oldGroupBooks);
                }

                // 기존 그룹의 태그들도 새로운 그룹으로 통합
                List<BookTag> oldGroupTags = bookTagRepositories.findByGroupIdxAndVersion(oldGroupIdx, 1);
                for (BookTag tag : oldGroupTags) {
                    mergeTagToGroup(groupIdx, tag.getTagName(), tag.getTagValue());
                }
                // 기존 그룹 태그 삭제
                bookTagRepositories.deleteByGroupIdx(oldGroupIdx);

                // 모든 멤버가 이동된 기존 빈 그룹 삭제
                bookGroupRepositories.deleteById(oldGroupIdx);
                log.info("Group merged: {} books moved from group {} to group {}",
                        oldGroupBooks != null ? oldGroupBooks.size() : 0, oldGroupIdx, groupIdx);
            } else {
                // 미그룹 도서 추가 또는 동일 그룹 재확인
                book.setGroupIdx(groupIdx);
                book.setGrouped(true);
                bookRepositories.save(book);
            }

            // 추가된 도서의 개별 태그를 그룹 태그로 통합
            List<BookTag> individualTags = bookTagRepositories.findByBookCodeAndVersion(bookCode, 0);
            for (BookTag tag : individualTags) {
                mergeTagToGroup(groupIdx, tag.getTagName(), tag.getTagValue());
                // 원본 태그는 통합되었음을 표시 (version 1로 변경하여 개별 노출 제외)
                tag.setVersion(1);
            }
            if (individualTags != null && !individualTags.isEmpty()) {
                bookTagRepositories.saveAll(individualTags);
            }

            syncGroupDate(groupIdx);
        });
    }

    /**
     * Makes the supplied books the naturally ordered volumes of one folder-based
     * group. The folder layout is authoritative, so this method also repairs the
     * grouping and sequence on later scans.
     */
    @Transactional
    public void synchronizeFolderGroup(String folderName, List<String> orderedBookCodes) {
        if (orderedBookCodes == null || orderedBookCodes.isEmpty()) {
            return;
        }

        Map<String, Book> booksByCode = bookRepositories.findByBookcodeIn(orderedBookCodes).stream()
                .collect(Collectors.toMap(Book::getBookcode, book -> book));
        List<Book> orderedBooks = orderedBookCodes.stream()
                .map(booksByCode::get)
                .filter(Objects::nonNull)
                .toList();
        if (orderedBooks.isEmpty()) {
            return;
        }

        Book firstBook = orderedBooks.get(0);
        int targetGroupIdx = orderedBooks.stream()
                .mapToInt(Book::getGroupIdx)
                .filter(groupIdx -> groupIdx > 0)
                .filter(groupIdx -> belongsOnlyToSameFolder(groupIdx, firstBook))
                .findFirst()
                .orElse(0);

        BookGroup targetGroup;
        if (targetGroupIdx == 0) {
            targetGroup = createGroup(folderName, "Auto generated group for folder " + folderName);
            targetGroupIdx = targetGroup.getGroupIdx();
        } else {
            targetGroup = bookGroupRepositories.findById(targetGroupIdx)
                    .orElseGet(() -> createGroup(folderName, "Auto generated group for folder " + folderName));
            targetGroupIdx = targetGroup.getGroupIdx();
            targetGroup.setName(folderName);
            targetGroup.setDescription("Auto generated group for folder " + folderName);
            bookGroupRepositories.save(targetGroup);
        }

        Set<Integer> previousGroupIds = orderedBooks.stream()
                .map(Book::getGroupIdx)
                .filter(groupIdx -> groupIdx > 0 && groupIdx != targetGroup.getGroupIdx())
                .collect(Collectors.toSet());

        for (int index = 0; index < orderedBooks.size(); index++) {
            Book book = orderedBooks.get(index);
            book.setGroupIdx(targetGroup.getGroupIdx());
            book.setGrouped(true);
            book.setSeq(index);
        }
        bookRepositories.saveAll(orderedBooks);

        for (int previousGroupIdx : previousGroupIds) {
            List<BookTag> previousTags = bookTagRepositories.findByGroupIdxAndVersion(previousGroupIdx, 1);
            for (BookTag tag : previousTags) {
                mergeTagToGroup(targetGroup.getGroupIdx(), tag.getTagName(), tag.getTagValue());
            }
            if (bookRepositories.findByGroupIdx(previousGroupIdx).isEmpty()) {
                bookTagRepositories.deleteByGroupIdx(previousGroupIdx);
                bookGroupRepositories.deleteById(previousGroupIdx);
            }
        }

        syncGroupDate(targetGroup.getGroupIdx());
        log.info("Folder group synchronized: {} ({} volumes)", folderName, orderedBooks.size());
    }

    private boolean belongsOnlyToSameFolder(int groupIdx, Book referenceBook) {
        List<Book> groupBooks = bookRepositories.findByGroupIdx(groupIdx);
        return !groupBooks.isEmpty() && groupBooks.stream()
                .allMatch(book -> book.getLibIdx() == referenceBook.getLibIdx()
                        && Objects.equals(book.getFileFolder(), referenceBook.getFileFolder()));
    }

    private void mergeTagToGroup(int groupIdx, String tagName, String tagValue) {
        boolean exists = bookTagRepositories.findByGroupIdxAndVersion(groupIdx, 1).stream()
                .anyMatch(t -> t.getTagName().equals(tagName) && t.getTagValue().equals(tagValue));

        if (!exists) {
            BookTag newTag = new BookTag();
            newTag.setGroupIdx(groupIdx);
            newTag.setTagName(tagName);
            newTag.setTagValue(tagValue);
            newTag.setVersion(1);
            newTag.setSeq(0);
            bookTagRepositories.save(newTag);
        }
    }

    @Transactional
    public void removeBookFromGroup(String bookCode) {
        Optional<Book> bookOpt = bookRepositories.findBookByBookcode(bookCode);
        bookOpt.ifPresent(book -> {
            int oldGroupIdx = book.getGroupIdx();

            // 그룹 이탈 시 현재 그룹의 모든 태그를 책에 복사해서 넣어줌
            if (oldGroupIdx != 0) {
                copyGroupTagsToBook(oldGroupIdx, bookCode);
            }

            book.setGroupIdx(0);
            book.setGrouped(false);
            bookRepositories.save(book);

            // 해당 도서가 가지고 있던 '통합된 태그(version 1)'들은 삭제 (이제 개별 태그 version 0가 생겼으므로)
            List<BookTag> migratedTags = bookTagRepositories.findByBookCodeAndVersion(bookCode, 1);
            if (migratedTags != null && !migratedTags.isEmpty()) {
                bookTagRepositories.deleteAll(migratedTags);
            }

            // 해당 그룹에 남은 도서가 없으면 그룹 삭제
            if (oldGroupIdx != 0) {
                if (bookRepositories.findByGroupIdx(oldGroupIdx).isEmpty()) {
                    bookGroupRepositories.deleteById(oldGroupIdx);
                    // 그룹 태그도 삭제
                    bookTagRepositories.deleteByGroupIdx(oldGroupIdx);
                    log.info("Empty group deleted: {}", oldGroupIdx);
                } else {
                    syncGroupDate(oldGroupIdx);
                }
            }
        });
    }

    private void copyGroupTagsToBook(int groupIdx, String bookCode) {
        List<BookTag> groupTags = bookTagRepositories.findByGroupIdxAndVersion(groupIdx, 1);
        for (BookTag gTag : groupTags) {
            boolean exists = bookTagRepositories.findByBookCodeAndVersion(bookCode, 0).stream()
                    .anyMatch(t -> t.getTagName().equals(gTag.getTagName())
                            && t.getTagValue().equals(gTag.getTagValue()));

            if (!exists) {
                BookTag newIndividualTag = new BookTag();
                newIndividualTag.setBookCode(bookCode);
                newIndividualTag.setTagName(gTag.getTagName());
                newIndividualTag.setTagValue(gTag.getTagValue());
                newIndividualTag.setGroupIdx(0);
                newIndividualTag.setVersion(0);
                bookTagRepositories.save(newIndividualTag);
            }
        }
    }

    @Transactional
    public void deleteGroup(int groupIdx) {
        // 그룹에 속한 책들의 그룹 정보 초기화
        List<Book> books = bookRepositories.findByGroupIdx(groupIdx);
        for (Book book : books) {
            // 그룹 삭제 시에도 각 책에 그룹 태그를 복사해줌
            copyGroupTagsToBook(groupIdx, book.getBookcode());

            book.setGroupIdx(0);
            book.setGrouped(false);

            // 통합되었던 태그들 정리
            List<BookTag> bookMigratedTags = bookTagRepositories.findByBookCodeAndVersion(book.getBookcode(), 1);
            if (bookMigratedTags != null && !bookMigratedTags.isEmpty()) {
                bookTagRepositories.deleteAll(bookMigratedTags);
            }
        }
        if (books != null && !books.isEmpty()) {
            bookRepositories.saveAll(books);
        }

        // 그룹 태그 삭제
        bookTagRepositories.deleteByGroupIdx(groupIdx);
        bookGroupRepositories.deleteById(groupIdx);
    }

    public List<BookGroup> findAll() {
        return bookGroupRepositories.findAll();
    }

    public Optional<com.fnthero.manhwa.dto.BookGroupDTO> getGroupDetail(int groupIdx) {
        return bookGroupRepositories.findById(groupIdx).map(group -> {
            // 1. Explicit group tags (version 1)
            List<BookTag> groupTags = bookTagRepositories.findByGroupIdxAndVersion(groupIdx, 1);

            // 2. Fetch unique tags from all books in this group (version 0)
            List<Book> groupBooks = bookRepositories.findByGroupIdx(groupIdx);
            List<String> bookCodes = groupBooks.stream().map(Book::getBookcode).toList();
            List<BookTag> memberTags = bookTagRepositories.findByBookCodeIn(bookCodes).stream()
                    .filter(t -> t.getVersion() == 0)
                    .toList();

            // Store in a Map to ensure uniqueness by (tagName, tagValue)
            Map<String, BookTag> combinedTagMap = new LinkedHashMap<>();
            // Group tags take precedence or just add them first
            for (BookTag tag : groupTags) {
                combinedTagMap.put(tag.getTagName() + ":" + tag.getTagValue(), tag);
            }
            for (BookTag tag : memberTags) {
                combinedTagMap.putIfAbsent(tag.getTagName() + ":" + tag.getTagValue(), tag);
            }

            return new com.fnthero.manhwa.dto.BookGroupDTO(group, new ArrayList<>(combinedTagMap.values()));
        });
    }

    public Optional<com.fnthero.manhwa.dto.BookGroupDTO> getGroupDetailByBookCode(String bookCode) {
        return bookRepositories.findBookByBookcode(bookCode).flatMap(book -> {
            if (book.getGroupIdx() > 0) {
                return getGroupDetail(book.getGroupIdx());
            } else {
                // 단독 도서를 위한 가상 그룹 생성
                BookGroup virtualGroup = new BookGroup();
                virtualGroup.setGroupIdx(0);
                virtualGroup.setName(book.getBookSubject() != null ? book.getBookSubject() : book.getFilename());
                virtualGroup.setDescription("Single book view");

                List<BookTag> tags = bookTagRepositories.findByBookCodeAndVersion(bookCode, 0);
                return Optional.of(new com.fnthero.manhwa.dto.BookGroupDTO(virtualGroup, tags));
            }
        });
    }

    public Optional<BookGroup> findById(int groupIdx) {
        return bookGroupRepositories.findById(groupIdx);
    }

    public List<BookDTO> findBooksByGroup(int groupIdx) {
        List<BookDTO> books = bookRepositories.findByGroupIdxDTO(groupIdx);
        if (books.isEmpty())
            return books;

        List<String> bookCodes = books.stream().map(BookDTO::getBookcode).toList();

        // 그룹 태그 (version 1)
        List<BookTag> groupTags = bookTagRepositories.findByGroupIdxAndVersion(groupIdx, 1);

        // 도서별 개별 태그 (version 0)
        List<BookTag> allIndividualTags = bookTagRepositories.findByBookCodeIn(bookCodes);
        Map<String, List<BookTag>> individualTagMap = allIndividualTags.stream()
                .filter(t -> t.getVersion() == 0)
                .collect(Collectors.groupingBy(BookTag::getBookCode));

        // 사용자별 최근 읽은 정보 조회
        List<BookRead> bookReadList = bookReadRepositories.findByBookReadId_NvId(SecurityUtils.getCurrentNvId());
        Map<String, BookRead> bookReadMap = bookReadList.stream()
                .filter(br -> br.getBookReadId() != null && br.getBookReadId().getBookCode() != null)
                .collect(Collectors.toMap(br -> br.getBookReadId().getBookCode(), br -> br, (a, b) -> a));

        for (BookDTO book : books) {
            List<BookTag> combined = new ArrayList<>(groupTags);
            combined.addAll(individualTagMap.getOrDefault(book.getBookcode(), new ArrayList<>()));
            book.setTags(combined);
            if (bookReadMap.containsKey(book.getBookcode())) {
                book.setBookRead(bookReadMap.get(book.getBookcode()));
            }
        }
        return books;
    }

    public List<BookDTO> findBooksByBookCode(String bookCode) {
        return bookRepositories.findBookByBookcode(bookCode).map(book -> {
            if (book.getGroupIdx() > 0) {
                return findBooksByGroup(book.getGroupIdx());
            } else {
                // 단독 도서인 경우 본인 한 권만 포함된 리스트 반환
                BookDTO dto = bookRepositories.findByBookcode(bookCode);
                if (dto != null) {
                    List<BookTag> tags = bookTagRepositories.findByBookCodeAndVersion(bookCode, 0);
                    dto.setTags(tags);
                    BookRead br = bookReadRepositories.findByBookReadId_BookCodeAndBookReadId_NvId(bookCode,
                            SecurityUtils.getCurrentNvId());
                    dto.setBookRead(br);
                    return List.of(dto);
                }
                return List.<BookDTO>of();
            }
        }).orElse(List.of());
    }

    @Transactional
    public BookGroup updateGroup(BookGroup group) {
        BookGroup existing = bookGroupRepositories.findById(group.getGroupIdx())
                .orElseThrow(() -> new RuntimeException("Group not found"));
        existing.setName(group.getName());
        existing.setDescription(group.getDescription());
        existing.setModifyDate(java.time.LocalDateTime.now());
        return bookGroupRepositories.save(existing);
    }

    @Transactional
    public void migration() {
        List<Book> books = bookRepositories.findAll();
        for (Book book : books) {
            if (!book.isGrouped() || book.getGroupIdx() == 0) {
                BookGroup group = new BookGroup();
                group.setName(book.getBookSubject() != null ? book.getBookSubject() : book.getFilename());
                group.setDescription("Auto generated group for " + book.getFilename());
                group = bookGroupRepositories.save(group);

                book.setGroupIdx(group.getGroupIdx());
                book.setGrouped(true);
                bookRepositories.save(book);
                syncGroupDate(group.getGroupIdx());
            }
        }
        tagMigration();
        log.info("Migration completed: All books are now grouped and tags migrated.");
    }

    @Transactional
    public void tagMigration() {
        // 1. 미아 태그 삭제 (도서 정보가 없는 태그)
        List<BookTag> allTags = bookTagRepositories.findAll();
        for (BookTag tag : allTags) {
            if (tag.getBookCode() != null && !tag.getBookCode().isEmpty()) {
                if (!bookRepositories.existsByBookcode(tag.getBookCode())) {
                    bookTagRepositories.delete(tag);
                    log.info("Deleted orphan tag: {} (bookCode: {})", tag.getTagValue(), tag.getBookCode());
                }
            } else if (tag.getGroupIdx() == 0 && tag.getVersion() == 0) {
                // bookCode도 없고 groupIdx도 없는 경우 삭제
                bookTagRepositories.delete(tag);
            }
        }

        // 2. 그룹별 태그 통합
        List<BookGroup> groups = bookGroupRepositories.findAll();
        for (BookGroup group : groups) {
            List<Book> groupBooks = bookRepositories.findByGroupIdx(group.getGroupIdx());
            List<String> bookCodes = groupBooks.stream().map(Book::getBookcode).toList();

            // 아직 이전되지 않은 태그들 조회
            List<BookTag> memberTags = bookTagRepositories.findByBookCodeIn(bookCodes).stream()
                    .filter(t -> t.getVersion() == 0)
                    .toList();

            for (BookTag tag : memberTags) {
                // 이미 해당 그룹에 동일한 태그가 있는지 확인
                boolean exists = bookTagRepositories.findByGroupIdxAndVersion(group.getGroupIdx(), 1).stream()
                        .anyMatch(t -> t.getTagName().equals(tag.getTagName())
                                && t.getTagValue().equals(tag.getTagValue()));

                if (!exists) {
                    // 새로운 그룹 태그 생성
                    BookTag newGroupTag = new BookTag();
                    newGroupTag.setGroupIdx(group.getGroupIdx());
                    newGroupTag.setTagName(tag.getTagName());
                    newGroupTag.setTagValue(tag.getTagValue());
                    newGroupTag.setVersion(1);
                    newGroupTag.setSeq(0); // 순서는 기본값
                    bookTagRepositories.save(newGroupTag);
                }

                // 원본 태그의 version을 1로 변경
                tag.setVersion(1);
                bookTagRepositories.save(tag);
            }
        }
    }

    @Transactional
    public void updateBookOrder(int groupIdx, List<String> bookCodes) {
        List<Book> books = bookRepositories.findByBookcodeIn(bookCodes);
        for (Book book : books) {
            int index = bookCodes.indexOf(book.getBookcode());
            if (index != -1 && book.getGroupIdx() == groupIdx) {
                book.setSeq(index);
            }
        }
        if (books != null && !books.isEmpty()) {
            bookRepositories.saveAll(books);
        }
        syncGroupDate(groupIdx);
        log.info("Group {} books order updated: {} items", groupIdx, bookCodes.size());
    }
}
