package com.fees.repository;

import com.fees.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, String> {
    boolean existsByStudentNumber(String studentNumber);
    boolean existsByEmail(String email);
}
