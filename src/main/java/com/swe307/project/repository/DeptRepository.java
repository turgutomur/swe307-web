package com.swe307.project.repository;

import com.swe307.project.model.Dept;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DeptRepository extends JpaRepository<Dept, Integer> {
    // MySQL işlemleri için hazır metotları kullanır.
}
