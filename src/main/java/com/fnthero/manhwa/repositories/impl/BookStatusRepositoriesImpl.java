package com.fnthero.manhwa.repositories.impl;

import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;

import com.fnthero.manhwa.models.BookStatus;
import com.fnthero.manhwa.repositories.BookStatusRepositoriesCustom;
import com.querydsl.jpa.impl.JPAQueryFactory;

public class BookStatusRepositoriesImpl extends QuerydslRepositorySupport implements BookStatusRepositoriesCustom {
  private final JPAQueryFactory queryFactory;

  public BookStatusRepositoriesImpl(JPAQueryFactory queryFactory) {
    super(BookStatus.class);
    this.queryFactory = queryFactory;

  }

}
