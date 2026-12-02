package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.models.BookLibrary;
import com.fnthero.manhwa.repositories.BookLibraryRepositoriesCustom;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;

@Repository
public class BookLibraryRepositoriesImpl extends QuerydslRepositorySupport implements BookLibraryRepositoriesCustom {
    private final JPAQueryFactory queryFactory;
    public BookLibraryRepositoriesImpl(JPAQueryFactory queryFactory) {
        super(BookLibrary.class);
        this.queryFactory=queryFactory;
    }
}
