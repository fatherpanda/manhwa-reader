package com.fnthero.manhwa.service;

import com.fnthero.manhwa.models.BookTag;
import com.fnthero.manhwa.repositories.BookTagRepositories;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TagService {

  @Autowired
  private BookTagRepositories bookTagRepositories;

  public List<String> getAllTags() {
    return bookTagRepositories.findAll().stream()
        .map(tag -> tag.getTagValue())
        .distinct()
        .collect(Collectors.toList());
  }

  @Transactional
  public String createTag(String tagValue, String bookCode) {
    // 태그가 이미 존재하는지 확인
    if (bookTagRepositories.existsByTagValueAndBookCode(tagValue, bookCode)) {
      throw new RuntimeException("Tag already exists");
    }
    BookTag bookTag = new BookTag();
    bookTag.setTagValue(tagValue);
    bookTag.setBookCode(bookCode);
    bookTag.setTagName("");
    bookTag.setSeq(0);
    bookTagRepositories.save(bookTag);
    return tagValue;
  }

  @Transactional
  public String updateTag(Map<String, String> params) {
    String oldTagValue = params.get("prevTagValue") != null ? params.get("prevTagValue") : "";
    String oldTagName = params.get("prevTagName") != null ? params.get("prevTagName") : "";
    String newTagValue = params.get("tagValue") != null ? params.get("tagValue") : "";
    String newTagName = params.get("tagName") != null ? params.get("tagName") : "";
    // 기존 태그를 가진 모든 BookTag의 태그 값을 업데이트
    if (oldTagName.isEmpty() && oldTagValue.isEmpty()) {
      BookTag bookTag = new BookTag();
      bookTag.setTagValue(newTagValue);
      bookTag.setBookCode("");
      bookTag.setTagName(newTagName);
      bookTagRepositories.save(bookTag);
    } else {
      bookTagRepositories.updateTagValue(oldTagName, oldTagValue,  newTagName, newTagValue);
    }
    return newTagName;
  }

  @Transactional
  public void updateTagName(List<BookTag> bookTags, String newTagName) {
    for (BookTag bookTag : bookTags) {
      bookTagRepositories.updateTagName(newTagName, bookTag.getTagName(), bookTag.getTagValue());
    }
  }

  @Transactional
  public void deleteTag(String tagName) {
    // 태그와 관련된 모든 BookTag 삭제
    bookTagRepositories.deleteByTagValue(tagName);
  }

  @Transactional
  public void deleteTags(List<BookTag> bookTags) {
    // 여러 태그와 관련된 모든 BookTag 삭제
    bookTagRepositories.deleteByTagValueIn(bookTags.stream().map(BookTag::getTagValue).collect(Collectors.toList()));
  }

  @Transactional
  public String mergeTags(List<BookTag> bookTags) {
    if (bookTags.size() < 2) {
      throw new RuntimeException("At least two tags must be selected for merging");
    }

    // 첫 번째 태그를 대상 태그로 사용
    String targetTag = bookTags.get(0).getTagValue();
    String targetTagName = bookTags.get(0).getTagName();

    // 나머지 태그들을 대상 태그로 병합
    for (int i = 1; i < bookTags.size(); i++) {
      String sourceTag = bookTags.get(i).getTagValue();
      String sourceTagName = bookTags.get(i).getTagName();
      bookTagRepositories.updateTagValue(sourceTagName, sourceTag,  targetTagName, targetTag);
    }

    return targetTag;
  }

  public boolean existsByTagValueAndBookCode(String tagValue, String bookCode) {
    return bookTagRepositories.existsByTagValueAndBookCode(tagValue, bookCode);
  }

  public boolean saveAll(List<BookTag> bookTags) {
    try {
      bookTagRepositories.saveAll(bookTags);
      return true;
    } catch (Exception e) {
      e.printStackTrace();
      return false;
    }
  }

  @Transactional
  public String assignCategory(List<BookTag> tags, String category) {
    for (BookTag tag : tags) {
      bookTagRepositories.updateName(tag, category);
    }
    return category;
  }
}