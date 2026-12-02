package com.fnthero.manhwa.lib;

import com.fnthero.manhwa.models.Book;
import com.fnthero.manhwa.models.BookTag;
import com.fnthero.manhwa.service.BookService;
import com.fnthero.manhwa.service.TagService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.attribute.FileTime;
import java.sql.Date;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class ApplicationStartupRunner implements CommandLineRunner {

    private final BookService bookService;
    private final TagService tagService;

    public ApplicationStartupRunner(BookService bookService, TagService tagService) {
        this.bookService = bookService;
        this.tagService = tagService;
    }

    @Override
    public void run(String... args) throws Exception {
        List<Book> bookList = bookService.listByTagGen();
        setFolderTag(bookList);
        setFilenameTag(bookList);
    }

    public void setFilenameTag(List<Book> bookList) {

        List<BookTag> bookTags = new ArrayList<>();
        for (Book book : bookList) {
            String text = book.getFilename();
            text = text.replaceAll("\\.zip", "");
            // 대괄호 안의 텍스트 추출 (괄호 포함)
            Map<String, List<String>> result = extractText(text);

            List<String> tags = result.get("tags");
            List<String> filteredTags = tags.stream()
                    .filter(tag -> !isNumeric(tag)) // 숫자로만 이루어진 문자열이 아닌 것만 필터링
                    .collect(Collectors.toList());

            String subject = result.get("subject").get(0);

            System.out.println(filteredTags);
            System.out.println(subject);
            filteredTags.stream().filter(tag -> !tagService.existsByTagValueAndBookCode(tag.toLowerCase(),
                    book.getBookcode())).forEach(d -> {
                        BookTag bookTag = new BookTag();
                        bookTag.setBookCode(book.getBookcode());
                        bookTag.setTagName("");
                        bookTag.setTagValue(d.toLowerCase());
                        bookTag.setSeq(0);
                        bookTags.add(bookTag);
                    });

            book.setTagGen(1);
            book.setBookSubject(subject);
        }
        tagService.saveAll(bookTags);
        bookService.saveAll(bookList);
    }

    public static boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        for (char c : str.toCharArray()) {
            if (!Character.isDigit(c)) {
                return false;
            }
        }
        return true;
    }

    public void setFolderTag(List<Book> bookList) {

        List<BookTag> bookTags = new ArrayList<>();
        for (Book book : bookList) {
            String[] tags = book.getFileFolder().split("/");
            for (String tag : tags) {
                if (!tag.isEmpty()) {
                    BookTag bookTag = new BookTag();
                    bookTag.setBookCode(book.getBookcode());
                    bookTag.setTagName("");
                    bookTag.setTagValue(tag);
                    bookTag.setSeq(0);
                    bookTags.add(bookTag);
                    System.out.println(tag);
                }
            }
            // System.out.println(book.getFileFolder());
        }
        bookService.bookTagSaveAll(bookTags);
    }

    public static long fileTimeToMillis(FileTime fileTime) {
        return fileTime.to(TimeUnit.MILLISECONDS);
    }

    public static Date fileTimeToSqlDate(FileTime fileTime) {
        long millis = fileTimeToMillis(fileTime);
        return new Date(millis);
    }

    public static Map<String, List<String>> extractText(String text) {
        List<String> tags = new ArrayList<>();

        // 대괄호([]) 안의 내용 찾기
        Matcher squareMatcher = Pattern.compile("\\[([^\\[\\]]+)\\]").matcher(text);
        while (squareMatcher.find()) {
            tags.add(squareMatcher.group(1));
        }

        // 중괄호 스타일 대괄호(【】) 안의 내용 찾기
        Matcher curlyMatcher = Pattern.compile("【([^【】]+)】").matcher(text);
        while (curlyMatcher.find()) {
            tags.add(curlyMatcher.group(1));
        }

        // 괄호(()) 안의 내용 찾기
        Matcher parenthesisMatcher = Pattern.compile("\\(([^()]+)\\)").matcher(text);
        while (parenthesisMatcher.find()) {
            tags.add(parenthesisMatcher.group(1));
        }

        // 제목(괄호, 대괄호, 중괄호 제거 후 남은 텍스트)
        String title = text.replaceAll("[\\[\\]【】()]", ""); // 괄호 제거
        for (String match : tags) {
            title = title.replace(match, "").trim();
        }

        // 결과 저장
        Map<String, List<String>> result = new HashMap<>();
        result.put("tags", tags);
        result.put("subject", Collections.singletonList(title));

        return result;
    }
}
