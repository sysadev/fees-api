package com.fees.controller;

import com.fees.dto.CreateStudentRequest;
import com.fees.entity.Student;
import com.fees.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/students")
@RequiredArgsConstructor
@Tag(name = "Students", description = "Student management")
public class StudentController {

    private final StudentService studentService;

    @GetMapping
    @Operation(summary = "List all students")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {

        Page<Student> result = studentService.listStudents(page, limit);
        return ResponseEntity.ok(pagedResponse(result, page, limit));
    }

    @PostMapping
    @Operation(summary = "Create a student")
    public ResponseEntity<Student> create(@Valid @RequestBody CreateStudentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.createStudent(req));
    }

    @GetMapping("/{studentId}")
    @Operation(summary = "Get a student by ID")
    public ResponseEntity<Student> get(@PathVariable String studentId) {
        return ResponseEntity.ok(studentService.getStudent(studentId));
    }

    @GetMapping("/{studentId}/balance")
    @Operation(summary = "Get student balance summary")
    public ResponseEntity<Map<String, Object>> balance(@PathVariable String studentId) {
        return ResponseEntity.ok(studentService.getBalanceSummary(studentId));
    }

    private Map<String, Object> pagedResponse(Page<?> page, int pageNum, int limit) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("data", page.getContent());
        m.put("total", page.getTotalElements());
        m.put("page", pageNum);
        m.put("limit", limit);
        return m;
    }
}
