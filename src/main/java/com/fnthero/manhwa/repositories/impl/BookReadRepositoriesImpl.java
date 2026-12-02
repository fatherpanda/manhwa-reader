package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.models.BookRead;
import com.fnthero.manhwa.repositories.BookReadRepositoriesCustom;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;

public class BookReadRepositoriesImpl extends QuerydslRepositorySupport implements BookReadRepositoriesCustom {
    private final JPAQueryFactory queryFactory;

    public BookReadRepositoriesImpl(JPAQueryFactory queryFactory) {
        super(BookRead.class);
        this.queryFactory=queryFactory;
    }

}
