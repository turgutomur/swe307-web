package com.swe307.project.repository;

import com.swe307.project.model.Emp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmpRepository extends JpaRepository<Emp, Integer> {
    // Çalışanları MySQL'den çekmek için kullanılır[cite: 43].
}