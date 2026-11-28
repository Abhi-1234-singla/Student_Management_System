package com.abhi.studentmanagement.repository;

import com.abhi.studentmanagement.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Course} entities.
 */
public interface CourseRepository extends JpaRepository<Course, Integer> {
}
