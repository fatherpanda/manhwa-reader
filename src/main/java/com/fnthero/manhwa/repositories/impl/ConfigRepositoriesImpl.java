package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.models.ConfigEntity;
import com.fnthero.manhwa.repositories.ConfigRepositoriesCustom;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;

@Repository
public class ConfigRepositoriesImpl extends QuerydslRepositorySupport implements ConfigRepositoriesCustom {
    private final JPAQueryFactory queryFactory;

    public ConfigRepositoriesImpl(JPAQueryFactory queryFactory) {
        super(ConfigEntity.class);
        this.queryFactory = queryFactory;
    }
}
