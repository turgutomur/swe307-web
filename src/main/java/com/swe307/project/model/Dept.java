package com.swe307.project.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "dept")
public class Dept {
    @Id
    private Integer deptno;  // Departman Numarası [cite: 59]
    private String dname;    // Departman Adı [cite: 59]
    private String loc;      // Konum [cite: 59]
}
