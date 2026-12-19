package com.coderaah.medtrack.doctor.service;

import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.exception.DuplicateSpecialtyException;
import com.coderaah.medtrack.doctor.exception.InvalidSpecialtyRequestException;
import com.coderaah.medtrack.doctor.exception.SpecialtyNotFoundException;
import com.coderaah.medtrack.doctor.repository.SpecialtyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class SpecialtyServiceTest {
    @Mock
    SpecialtyRepository specialtyRepository;

    @InjectMocks
    SpecialtyService specialtyService;

    @Test
    void getAllSpecialties_returnAllSpecialties() {

        //step1: arrange -> prepare test data
        Specialty cardiology = new Specialty("CARD", "Cardiology");
        Specialty neurology = new Specialty("NEUR", "Neurology");

        //step1: arrange -> define mock repository behavior
        when(specialtyRepository.findAll())
                .thenReturn(List.of(cardiology, neurology));

        //step2: act: call the actual behavior
        List<Specialty> specialties = specialtyService.getAllSpecialties();

        //step3: assert: check the result
        assertEquals(2, specialties.size());
    }

    @Test
    void createSpecialty_returnSpecialty() {

        // step1: arrange -> prepare test data
        Specialty specialty = new Specialty("Derm", "Dermatology");

        // step1: arrange -> define mock repository behavior
        when(specialtyRepository.save(specialty))
                .thenReturn(specialty);

        // step2: act -> call the real service method
        Specialty result = specialtyService.createSpecialty(specialty);

        // step3: assert -> see the final test result
        assertEquals(specialty, result);
    }

    @Test
    void DuplicateSpecialtyCodeTest(){
        //Step1: arrange -> prepare test data
        Specialty specialty = new Specialty("Derm", "Dermatology");

        when(specialtyRepository.existsByCode(specialty.getCode()))
                .thenReturn(true);

        //Step3: Act & Assert
        assertThrows(
                DuplicateSpecialtyException.class,
                () -> specialtyService.createSpecialty(specialty)
        );
        // verify that save was never called
        verify(specialtyRepository,never()).save(any(Specialty.class));
    }

    @Test
    void duplicateSpecialtyNameTest(){
        Specialty specialty = new Specialty("Skin", "Dermatology");

        when(specialtyRepository.existsByName(specialty.getName()))
        .thenReturn(true);
        assertThrows(
                DuplicateSpecialtyException.class,
                () -> specialtyService.createSpecialty(specialty)
        );
        // Verify that save was never called
        verify(specialtyRepository, never()).save(any(Specialty.class));
    }


    @Test
    void blankSpecialtyCodeTest(){
        //step1 -> arrange data
        Specialty specialty = new Specialty("", "Dermatology");

        //step2: act and assert
        assertThrows(
                InvalidSpecialtyRequestException.class,
                () -> specialtyService.createSpecialty(specialty)
               );
        // step3: verify repository was not used
        verifyNoInteractions(specialtyRepository);
    }

    @Test
    void blankSpecialtyNameTest(){
        //step1: arrange
        Specialty specialty = new Specialty("Derm", "");

        //step2: act & assert
        assertThrows(
                InvalidSpecialtyRequestException.class,
                () -> specialtyService.createSpecialty(specialty)
        );
        // Verify
        verify(specialtyRepository, never()).save(any(Specialty.class));
    }


    // test by id
    @Test
    void getSpecialtyByIdTest(){

        //step1: arrange
        Long specialtyId = 1L;
        Specialty specialty = new Specialty("DERM", "Dermatology");

        when(specialtyRepository.findById(specialtyId))
                .thenReturn(Optional.of(specialty));
        // Act
        Specialty result = specialtyService.getSpecialtyById(specialtyId);
        // Assert
        assertEquals(specialty, result);
    }

    @Test
    void getSpecialtyById_notFoundTest() {

        // Arrange
        Long specialtyId = 999L;
        when(specialtyRepository.findById(specialtyId))
                .thenReturn(Optional.empty());
        // Act & Assert
        assertThrows(
                SpecialtyNotFoundException.class,
                () -> specialtyService.getSpecialtyById(specialtyId)
        );

    }

}
