package com.fees.service;

import com.fees.dto.CreateStudentRequest;
import com.fees.entity.Student;
import com.fees.exception.NotFoundException;
import com.fees.repository.InvoiceRepository;
import com.fees.repository.StudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock private StudentRepository studentRepository;
    @Mock private InvoiceRepository invoiceRepository;

    @InjectMocks private StudentService studentService;

    @Test
    @DisplayName("getStudent throws NotFoundException for unknown ID")
    void getStudentNotFound() {
        when(studentRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getStudent("unknown"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Student not found");
    }

    @Test
    @DisplayName("createStudent assigns an ID and persists")
    void createStudentPersists() {
        CreateStudentRequest req = new CreateStudentRequest(
                "STU-001", "Alice Smith", "alice@uni.edu", "Computer Science");

        when(studentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Student result = studentService.createStudent(req);

        assertThat(result.getId()).startsWith("stu_");
        assertThat(result.getName()).isEqualTo("Alice Smith");
        assertThat(result.getEmail()).isEqualTo("alice@uni.edu");
        verify(studentRepository).save(any());
    }
}
