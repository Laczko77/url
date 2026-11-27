package com.shortener.repository;

import com.shortener.entity.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * JPA repository a kattintási események kezeléséhez.
 */
public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByShortUrlId(Long shortUrlId);
}
