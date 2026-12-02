package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.BookTag;

import java.util.List;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookTagRepositories extends JpaRepository<BookTag, Long>, BookTagRepositoriesCustom {
  public List<BookTag> findByBookCode(String bookCode);

  List<BookTag> findByBookCodeAndVersion(String bookCode, int version);

  List<BookTag> findByBookCodeIn(List<String> bookCodes);

  boolean existsByTagValueAndBookCode(String tagValue, String bookCode);

  List<BookTag> findByGroupIdx(int groupIdx);

  List<BookTag> findByGroupIdxAndVersion(int groupIdx, int version);

  List<BookTag> findByGroupIdxInAndVersion(List<Integer> groupIdxs, int version);

  boolean existsByTagValue(String tagValue);

  @Modifying
  @Query("UPDATE BookTag bt SET bt.tagValue = :newTagValue, bt.tagName = :newTagName WHERE bt.tagValue = :oldTagValue AND bt.tagName = :oldTagName")
  void updateTagValue(@Param("oldTagName") String oldTagName, @Param("oldTagValue") String oldTagValue,
      @Param("newTagName") String newTagName,
      @Param("newTagValue") String newTagValue);

  @Modifying
  @Query("UPDATE BookTag bt SET bt.tagName = :newTagName WHERE bt.tagValue = :oldTagValue AND bt.tagName = :oldTagName")
  void updateTagName(@Param("newTagName") String newTagName, @Param("oldTagName") String oldTagName,
      @Param("oldTagValue") String oldTagValue);

  void deleteByTagValue(String tagValue);

  void deleteByTagValueIn(List<String> tagValues);

  @Transactional
  void deleteByBookCode(String bookCode);

  @Transactional
  void deleteByGroupIdx(int groupIdx);

  @Transactional
  void deleteByGroupIdxAndTagValue(int groupIdx, String tagValue);

  void deleteByBookCodeAndTagValue(String bookCode, String tagValue);
}
