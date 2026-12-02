package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.models.BookPage;
import com.fnthero.manhwa.repositories.BookPageRepositoriesCustom;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;

import static com.fnthero.manhwa.models.QBookPage.bookPage;

@Repository
public class BookPageRepositoriesImpl extends QuerydslRepositorySupport implements BookPageRepositoriesCustom {
    private final JPAQueryFactory queryFactory;

    public BookPageRepositoriesImpl(JPAQueryFactory queryFactory) {
        super(BookPage.class);
        this.queryFactory = queryFactory;
    }

}
