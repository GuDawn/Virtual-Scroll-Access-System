package com.vsas.repository;

import com.vsas.entity.Scroll;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScrollRepository extends JpaRepository<Scroll, Long> {

    List<Scroll> findByNameContainingIgnoreCase(String name); 

    @Query("""
        SELECT s FROM Scroll s
        WHERE (:name IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:uploaderId IS NULL OR s.uploader.id = :uploaderId)
          AND (:scrollId IS NULL OR s.id = :scrollId)
          AND (:start IS NULL OR s.uploadDate >= :start)
          
    """)
    List<Scroll> search(
        @Param("name") String name,
        @Param("uploaderId") Long uploaderId,
        @Param("scrollId") Long scrollId,
        @Param("start") LocalDateTime start 
        
    );

    @Query(value = """
        SELECT s FROM Scroll s
        WHERE (:name IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:uploaderId IS NULL OR s.uploader.id = :uploaderId)
          AND (:scrollId IS NULL OR s.id = :scrollId)
          AND (:start IS NULL OR s.uploadDate >= :start)
        """,
        countQuery = """
        SELECT COUNT(s) FROM Scroll s
        WHERE (:name IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:uploaderId IS NULL OR s.uploader.id = :uploaderId)
          AND (:scrollId IS NULL OR s.id = :scrollId)
          AND (:start IS NULL OR s.uploadDate >= :start)
        """
    )
    Page<Scroll> searchPaged(
        @Param("name") String name,
        @Param("uploaderId") Long uploaderId,
        @Param("scrollId") Long scrollId,
        @Param("start") LocalDateTime start,
        Pageable pageable
    );
}
