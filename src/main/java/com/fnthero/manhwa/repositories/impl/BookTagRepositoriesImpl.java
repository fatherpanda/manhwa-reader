package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.dto.BookTagCountDTO;
import com.fnthero.manhwa.models.BookTag;

import com.fnthero.manhwa.repositories.BookTagRepositoriesCustom;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;
import static com.fnthero.manhwa.models.QBookTag.bookTag;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class BookTagRepositoriesImpl extends QuerydslRepositorySupport implements BookTagRepositoriesCustom {
    public BookTagRepositoriesImpl(JPAQueryFactory queryFactory) {
        super(BookTag.class);
    }

    @Override
    public List<Map<String, String>> listGroupValue() {
        return from(bookTag).select(bookTag.tagName, bookTag.tagValue).groupBy(
                bookTag.tagName, bookTag.tagValue).orderBy(bookTag.tagName.asc(), bookTag.tagValue.asc()).fetch()
                .stream()
                .map(tuple -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("tagName", tuple.get(bookTag.tagName));
                    map.put("tagValue", tuple.get(bookTag.tagValue));
                    return map;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<BookTag> listByArrayBookCode(List<String> bookCodeList) {
        return from(bookTag).where(bookTag.bookCode.in(bookCodeList)).fetch();
    }

    @Override
    public List<Long> findByTagValueAndTagNameGroup(String tagValue, String tagName) {
        return from(bookTag).select(bookTag.id.min())
                .where(bookTag.tagValue.eq(tagValue).and(bookTag.tagName.eq(tagName)))
                .groupBy(bookTag.bookCode, bookTag.tagValue, bookTag.tagName).having(bookTag.id.count().gt(1)).fetch();
    }

    @Override
    public boolean updateName(BookTag bookTagBean, String tagName) {
        long cnt = update(bookTag).set(bookTag.tagName, tagName)
                .where(bookTag.tagName.eq(bookTagBean.getTagName()).and(bookTag.tagValue.eq(bookTagBean.getTagValue())))
                .execute();
        if (cnt == 0) {
            return false;
        }
        return true;
    }

    @Override
    public List<BookTagCountDTO> listByTagCount() {
        return from(bookTag).select(
                Projections.constructor(BookTagCountDTO.class, bookTag.tagName, bookTag.tagValue, bookTag.id.count())).
        // where(bookTag.tagName.in("author","group")).
                groupBy(bookTag.tagName, bookTag.tagValue).orderBy(bookTag.tagName.asc(), bookTag.tagValue.asc())
                .fetch();
    }
}
