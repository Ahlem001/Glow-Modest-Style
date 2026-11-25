package com.glowmodest.catalog.routine.repository;

import com.glowmodest.catalog.routine.entity.Routine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoutineRepository extends JpaRepository<Routine, Long> {

    @Query("""
            select distinct r from Routine r
            where (:q is null
                   or lower(r.title) like lower(concat('%', :q, '%'))
                   or lower(coalesce(r.description, '')) like lower(concat('%', :q, '%')))
              and (:routineType is null
                   or lower(coalesce(r.routineType, '')) = lower(:routineType))
            """)
    Page<Routine> search(@Param("q") String q,
                         @Param("routineType") String routineType,
                         Pageable pageable);
}
