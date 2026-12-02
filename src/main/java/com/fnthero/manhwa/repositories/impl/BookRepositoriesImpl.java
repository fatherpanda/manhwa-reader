package com.fnthero.manhwa.repositories.impl;

import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.models.Book;
import com.fnthero.manhwa.repositories.BookRepositoriesCustom;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.jpa.JPQLQuery;
import com.querydsl.core.types.dsl.CaseBuilder;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.support.Querydsl;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;
import com.fnthero.manhwa.models.QBook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.fnthero.manhwa.models.QBook.book;
import static com.fnthero.manhwa.models.QBookTag.bookTag;
import static com.fnthero.manhwa.models.QBookLibrary.bookLibrary;
import static com.fnthero.manhwa.models.QBookGroup.bookGroup;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.core.types.ExpressionUtils;

@Repository
public class BookRepositoriesImpl extends QuerydslRepositorySupport implements BookRepositoriesCustom {

        public BookRepositoriesImpl(EntityManager entityManager) {
                super(Book.class);
                setEntityManager(entityManager);
        }

        @Override
        public BookDTO findByBookcode(String bookcode) {
                QBook bookSub = new QBook("bookSub");
                return from(book)
                                .select(Projections.fields(BookDTO.class, book.idx, book.libIdx, book.groupIdx,
                                                book.isGrouped,
                                                book.version, book.bookcode,
                                                bookGroup.name.coalesce(book.bookSubject).as("bookSubject"),
                                                book.filename, book.filesize, book.fileMime,
                                                bookLibrary.path.append(book.fileFolder).append(book.filename)
                                                                .as("filepath"),
                                                book.fileFolder,
                                                new CaseBuilder()
                                                                .when(bookGroup.groupIdx.isNotNull())
                                                                .then(bookGroup.lastFileModifyDate)
                                                                .otherwise(book.last_modify_date)
                                                                .as("last_modify_date"),
                                                book.totalPage, book.mainPage, book.MD5, book.fileType,
                                                book.fileCreateTime, book.tagGen, book.view,
                                                ExpressionUtils.as(
                                                                new CaseBuilder()
                                                                                .when(book.groupIdx.eq(0)).then(1L)
                                                                                .otherwise(
                                                                                                JPAExpressions.select(
                                                                                                                bookSub.count())
                                                                                                                .from(bookSub)
                                                                                                                .where(bookSub.groupIdx
                                                                                                                                .eq(book.groupIdx))),
                                                                "groupCount")))
                                .leftJoin(bookLibrary).on(book.libIdx.eq(bookLibrary.idx))
                                .leftJoin(bookGroup).on(book.groupIdx.eq(bookGroup.groupIdx))
                                .where(book.bookcode.eq(bookcode))
                                .fetchFirst();
        }

        @Override
        public List<BookDTO> findByLibIdx(int libIdx) {
                QBook bookSub = new QBook("bookSub");
                return from(book)
                                .select(Projections.fields(BookDTO.class, book.idx, book.libIdx, book.groupIdx,
                                                book.isGrouped,
                                                book.version, book.bookcode,
                                                bookGroup.name.coalesce(book.bookSubject).as("bookSubject"),
                                                book.filename, book.filesize, book.fileMime,
                                                bookLibrary.path.append(book.fileFolder).append(book.filename)
                                                                .as("filepath"),
                                                book.fileFolder,
                                                new CaseBuilder()
                                                                .when(bookGroup.groupIdx.isNotNull())
                                                                .then(bookGroup.lastFileModifyDate)
                                                                .otherwise(book.last_modify_date)
                                                                .as("last_modify_date"),
                                                book.totalPage, book.mainPage, book.MD5, book.fileType,
                                                book.fileCreateTime, book.tagGen, book.view,
                                                ExpressionUtils.as(
                                                                new CaseBuilder()
                                                                                .when(book.groupIdx.eq(0)).then(1L)
                                                                                .otherwise(
                                                                                                JPAExpressions.select(
                                                                                                                bookSub.count())
                                                                                                                .from(bookSub)
                                                                                                                .where(bookSub.groupIdx
                                                                                                                                .eq(book.groupIdx))),
                                                                "groupCount")))
                                .leftJoin(bookLibrary).on(book.libIdx.eq(bookLibrary.idx))
                                .leftJoin(bookGroup).on(book.groupIdx.eq(bookGroup.groupIdx))
                                .where(book.libIdx.eq(libIdx)).fetch();
        }

        @Override
        public List<BookDTO> findByGroupIdxDTO(int groupIdx) {
                QBook bookSub = new QBook("bookSub");
                return from(book)
                                .select(Projections.fields(BookDTO.class, book.idx, book.libIdx, book.groupIdx,
                                                book.isGrouped,
                                                book.version, book.bookcode,
                                                bookGroup.name.coalesce(book.bookSubject).as("bookSubject"),
                                                book.filename, book.filesize, book.fileMime,
                                                bookLibrary.path.append(book.fileFolder).append(book.filename)
                                                                .as("filepath"),
                                                book.fileFolder,
                                                new CaseBuilder()
                                                                .when(bookGroup.groupIdx.isNotNull())
                                                                .then(bookGroup.lastFileModifyDate)
                                                                .otherwise(book.last_modify_date)
                                                                .as("last_modify_date"),
                                                book.totalPage, book.mainPage, book.MD5, book.fileType,
                                                book.fileCreateTime, book.tagGen, book.view,
                                                ExpressionUtils.as(
                                                                new CaseBuilder()
                                                                                .when(book.groupIdx.eq(0)).then(1L)
                                                                                .otherwise(
                                                                                                JPAExpressions.select(
                                                                                                                bookSub.count())
                                                                                                                .from(bookSub)
                                                                                                                .where(bookSub.groupIdx
                                                                                                                                .eq(book.groupIdx))),
                                                                "groupCount")))
                                .leftJoin(bookLibrary).on(book.libIdx.eq(bookLibrary.idx))
                                .leftJoin(bookGroup).on(book.groupIdx.eq(bookGroup.groupIdx))
                                .where(book.groupIdx.eq(groupIdx))
                                .orderBy(book.seq.asc(), book.idx.asc())
                                .fetch();
        }

        @Override
        public List<Book> getList() {
                return from(book).orderBy(book.filename.asc()).fetch();
        }

        @Override
        public List<Book> getNullMD5() {
                return from(book).where(book.totalPage.eq(0).and(book.fileType.eq(0))).fetch();
        }

        @Override
        public Page<BookDTO> getPage(Pageable pageable, int lib_idx, String path, String searchStr, List<String> tags,
                        Long seed) {
                List<OrderSpecifier<?>> orderSpecifiers = new ArrayList<>();

                if (pageable.getSort().isSorted()) {
                        for (Sort.Order order : pageable.getSort()) {
                                if (order.getProperty().equals("_random")) {
                                        if (seed != null) {
                                                // H2에서 RAND(seed)는 상수로 취급될 수 있으므로 고유값(idx)을 섞어 행마다 다른 결과를 유도함
                                                orderSpecifiers.add(Expressions
                                                                .numberTemplate(Double.class,
                                                                                "RAND(" + seed + " + {0})", book.idx)
                                                                .asc());
                                        } else {
                                                orderSpecifiers.add(Expressions.numberTemplate(Double.class, "RAND()")
                                                                .asc());
                                        }
                                        orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.idx));
                                } else {
                                        Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                                        switch (order.getProperty()) {
                                                case "bookSubject":
                                                        orderSpecifiers.add(new OrderSpecifier<>(direction,
                                                                        book.bookSubject));
                                                        orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.idx));
                                                        break;
                                                case "idx":
                                                        orderSpecifiers.add(new OrderSpecifier<>(direction, book.idx));
                                                        break;
                                                case "filesize":
                                                        orderSpecifiers.add(
                                                                        new OrderSpecifier<>(direction, book.filesize));
                                                        orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.idx));
                                                        break;
                                                case "filename":
                                                        orderSpecifiers.add(new OrderSpecifier<>(direction,
                                                                        book.filename.length()));
                                                        orderSpecifiers.add(new OrderSpecifier<>(direction,
                                                                        book.filename.lower()));
                                                        orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.idx));
                                                        break;
                                                case "fileCreateTime":
                                                        orderSpecifiers.add(new OrderSpecifier<>(direction,
                                                                        book.fileCreateTime));
                                                        orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.idx));
                                                        break;
                                                default:
                                                        break;
                                        }
                                }
                        }
                }

                if (orderSpecifiers.isEmpty()) {
                        orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.idx));
                }

                BooleanBuilder builder = new BooleanBuilder();
                if (lib_idx != 0) {
                        builder.and(book.libIdx.eq(lib_idx));
                }
                if (searchStr != null && !searchStr.isEmpty()) {
                        builder.and(book.bookSubject.containsIgnoreCase(searchStr)
                                        .or(book.filename.containsIgnoreCase(searchStr)));
                }
                if (tags != null && !tags.isEmpty()) {
                        JPQLQuery<String> indivSubQuery = from(bookTag)
                                        .select(bookTag.bookCode)
                                        .where(bookTag.tagValue.in(tags).and(bookTag.bookCode.isNotNull()))
                                        .groupBy(bookTag.bookCode)
                                        .having(bookTag.tagValue.countDistinct().goe(tags.size()));

                        JPQLQuery<Integer> groupSubQuery = from(bookTag)
                                        .select(bookTag.groupIdx)
                                        .where(bookTag.tagValue.in(tags).and(bookTag.groupIdx.gt(0)))
                                        .groupBy(bookTag.groupIdx)
                                        .having(bookTag.tagValue.countDistinct().goe(tags.size()));

                        builder.and(book.bookcode.in(indivSubQuery).or(book.groupIdx.in(groupSubQuery)));
                }
                builder.and(book.fileType.eq(0));

                QBook bookSub = new QBook("bookSub");
                QBook bookSub2 = new QBook("bookSub2");
                BooleanBuilder minimumSequenceScope = new BooleanBuilder(bookSub2.groupIdx.eq(book.groupIdx));
                BooleanBuilder representativeScope = new BooleanBuilder(bookSub.groupIdx.eq(book.groupIdx));
                if (lib_idx != 0) {
                        // 서로 다른 라이브러리의 책이 한 그룹에 있어도 현재 선택한
                        // 라이브러리 내에서 대표 권을 계산한다.
                        minimumSequenceScope.and(bookSub2.libIdx.eq(lib_idx));
                        representativeScope.and(bookSub.libIdx.eq(lib_idx));
                }
                representativeScope.and(bookSub.seq.eq(
                                JPAExpressions.select(bookSub2.seq.min())
                                                .from(bookSub2)
                                                .where(minimumSequenceScope)));

                // groupIdx == 0 (단독 도서) 또는 groupIdx > 0인 경우 선택한 라이브러리 내
                // 최소 seq & 최소 idx 대표 도서 1권만 선택
                builder.and(book.groupIdx.eq(0).or(
                                book.groupIdx.gt(0).and(
                                                book.idx.eq(
                                                                JPAExpressions.select(bookSub.idx.min())
                                                                                .from(bookSub)
                                                                                .where(representativeScope)))));

                // 1. Lightweight count query
                long totalCount = from(book)
                                .where(builder)
                                .fetchCount();

                if (totalCount == 0) {
                        return new PageImpl<>(new ArrayList<>(), pageable, 0);
                }

                Querydsl querydsl = getQuerydsl();
                if (querydsl == null) {
                        return new PageImpl<>(new ArrayList<>(), pageable, totalCount);
                }

                // 2. Stage 1: Fetch only IDs for the current page
                JPQLQuery<Integer> idQuery = from(book)
                                .select(book.idx)
                                .where(builder)
                                .orderBy(orderSpecifiers.toArray(new OrderSpecifier[0]))
                                .offset(pageable.getOffset())
                                .limit(pageable.getPageSize());

                List<Integer> pagedIds = idQuery.fetch();

                if (pagedIds.isEmpty()) {
                        return new PageImpl<>(new ArrayList<>(), pageable, totalCount);
                }

                // 3. Stage 2: Fetch full DTOs for the selected IDs
                JPQLQuery<BookDTO> fullQuery = from(book)
                                .select(Projections.fields(BookDTO.class,
                                                book.idx, book.libIdx, book.groupIdx, book.isGrouped,
                                                book.version, book.bookcode,
                                                bookGroup.name.coalesce(book.bookSubject).as("bookSubject"),
                                                book.filename, book.filesize, book.fileMime,
                                                bookLibrary.path.append(book.fileFolder).append(book.filename)
                                                                .as("filepath"),
                                                book.fileFolder,
                                                new CaseBuilder()
                                                                .when(bookGroup.groupIdx.isNotNull())
                                                                .then(bookGroup.lastFileModifyDate)
                                                                .otherwise(book.last_modify_date)
                                                                .as("last_modify_date"),
                                                book.totalPage, book.mainPage, book.MD5, book.fileType,
                                                book.fileCreateTime, book.tagGen, book.view,
                                                ExpressionUtils.as(
                                                                new CaseBuilder()
                                                                                .when(book.groupIdx.eq(0)).then(1L)
                                                                                .otherwise(
                                                                                                JPAExpressions.select(
                                                                                                                bookSub.count())
                                                                                                                .from(bookSub)
                                                                                                                .where(bookSub.groupIdx
                                                                                                                                .eq(book.groupIdx))),
                                                                "groupCount")))
                                .leftJoin(bookLibrary).on(book.libIdx.eq(bookLibrary.idx))
                                .leftJoin(bookGroup).on(book.groupIdx.eq(bookGroup.groupIdx))
                                .where(book.idx.in(pagedIds));

                List<BookDTO> unorderedBooks = fullQuery.fetch();

                // 4. Sort the result back to the original order
                Map<Integer, BookDTO> bookMap = unorderedBooks.stream()
                                .collect(Collectors.toMap(BookDTO::getIdx, b -> b,
                                                (existing, replacement) -> existing));

                List<BookDTO> books = pagedIds.stream()
                                .map(bookMap::get)
                                .filter(java.util.Objects::nonNull)
                                .collect(Collectors.toList());

                return new PageImpl<>(books, pageable, totalCount);
        }

        @Override
        public Page<Book> findByTags(int lib_idx, String path, String searchStr, List<String> tags, Pageable pageable) {
                List<OrderSpecifier<?>> orderSpecifiers = new ArrayList<>();
                orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.filename.length()));
                orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, book.filename.lower()));

                BooleanBuilder builder = new BooleanBuilder();
                if (lib_idx != 0) {
                        builder.and(book.libIdx.eq(lib_idx));
                }
                if (path != null && !path.isEmpty()) {
                        builder.and(book.fileFolder.eq(path));
                }
                if (!searchStr.isEmpty()) {
                        builder.and(book.bookSubject.contains(searchStr));
                }
                builder.and(bookTag.tagValue.in(tags));

                JPQLQuery<Book> query = from(book)
                                .leftJoin(bookTag)
                                .on(book.bookcode.eq(bookTag.bookCode))
                                .where(builder)
                                .groupBy(book)
                                .having(bookTag.tagValue.countDistinct().eq((long) tags.size()))
                                .orderBy(orderSpecifiers.toArray(new OrderSpecifier[0]));

                List<Book> books = getQuerydsl().applyPagination(
                                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()), query).fetch();
                long totalCount = query.fetchCount();
                return new PageImpl<>(books, pageable, totalCount);
        }

}
