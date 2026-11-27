package com.shortener.repository;

import com.shortener.entity.ShortUrl;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository a rövidített URL-ek kezeléséhez.
 */
public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    Optional<ShortUrl> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    List<ShortUrl> findAllByOrderByClickCountDescCreatedAtDesc();

    @Query(value = "SELECT nextval('short_code_seq')", nativeQuery = true)
    long getNextShortCodeSequence();

    @Modifying
    @Query("UPDATE ShortUrl s SET s.clickCount = s.clickCount + 1 WHERE s.id = :id")
    int incrementClickCount(@Param("id") Long id);
}
