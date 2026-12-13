package com.lims.laboratory.repository;

import com.lims.laboratory.model.NewsItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsItemRepository
extends JpaRepository<NewsItem, Long> {
    public List<NewsItem> findByActiveTrueOrderBySortOrderAscPublishedAtDesc();

    public List<NewsItem> findAllByOrderBySortOrderAscPublishedAtDesc();
}

