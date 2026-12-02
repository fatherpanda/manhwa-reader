package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.models.Member;
import com.fnthero.manhwa.repositories.MemberRepositoriesCustom;
import com.querydsl.jpa.JPQLQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;

import java.util.List;

import static com.fnthero.manhwa.models.QMember.member;

@Repository
public class MemberRepositoriesImpl extends QuerydslRepositorySupport implements MemberRepositoriesCustom {
    private final JPAQueryFactory queryFactory;

    public MemberRepositoriesImpl(JPAQueryFactory queryFactory)
    {
        super(Member.class);
        this.queryFactory=queryFactory;
    }

    @Override
    public Page<Member> list(Pageable pageable) {
        JPQLQuery<Member> query=from(member);
        List<Member> memberList=getQuerydsl().applyPagination(pageable, query).fetch();
        long totalCount=query.fetchCount();
        return new PageImpl<>(memberList, pageable, totalCount);
    }

}
