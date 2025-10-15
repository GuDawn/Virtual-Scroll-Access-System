package com.vsas.repository;

import com.vsas.entity.Scroll;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScrollRepository extends JpaRepository<Scroll, Long> {
    // List<Scroll> findByUploader(User uploader);
    List<Scroll> findByNameContainingIgnoreCase(String name);
}
