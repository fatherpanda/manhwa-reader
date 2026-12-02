package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.BookGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookGroupRepositories extends JpaRepository<BookGroup, Integer> {
    Optional<BookGroup> findByName(String name);
}
