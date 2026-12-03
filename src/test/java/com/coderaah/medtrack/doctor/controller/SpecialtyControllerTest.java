package com.coderaah.medtrack.doctor.controller;


import com.coderaah.medtrack.doctor.domain.Specialty;
import com.coderaah.medtrack.doctor.exception.DuplicateSpecialtyException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import com.coderaah.medtrack.doctor.service.SpecialtyService;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.ArgumentMatchers.any;

import org.springframework.http.MediaType;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@ExtendWith(MockitoExtension.class)
public class SpecialtyControllerTest {

    @Mock
    SpecialtyService specialtyService;

    @InjectMocks
    SpecialtyController specialtyController;

    private MockMvc mockMvc;
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(specialtyController)
                .build();
    }

    @Test
    void createSpecialtySuccessfully() throws Exception {
        Specialty specialty = new Specialty("CARD", "Cardiology");
        when(specialtyService.createSpecialty(any(Specialty.class)))
                .thenReturn(specialty);

        mockMvc.perform(post("/api/specialties")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
            {
                "code": "CARD",
                "name": "Cardiology"
            }
            """))
            .andExpect(status().isCreated());
    }

    // test getting all specialties successfully
    @Test
    void getAllSpecialtiesSuccessfully() throws Exception {
        Specialty cardiology = new Specialty("CARD", "Cardiology");
        Specialty neurology = new Specialty("NEUR", "Neurology");

        List<Specialty> specialties = List.of(cardiology, neurology);

        when(specialtyService.getAllSpecialties())
                .thenReturn(specialties);
        mockMvc.perform(get("/api/specialties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value(cardiology.getName()))
                .andExpect(jsonPath("$[0].code").value(cardiology.getCode()))
                .andExpect(jsonPath("$[1].name").value(neurology.getName()))
                .andExpect(jsonPath("$[1].code").value(neurology.getCode()));
    }

    // Verifies that a blank specialty code returns HTTP 400 Bad Request.
    @Test
    void createSpecialtyWithBlankCode() throws Exception {
        mockMvc.perform(post("/api/specialties")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
            {
                "code": "",
                "name": "Cardiology"
            }
            """))
        .andExpect(status().isBadRequest());
        verify(specialtyService, never()).createSpecialty(any(Specialty.class));
    }

    // Verifies that a duplicate specialty code returns HTTP 409 Conflict.
    @Test
    void createSpecialtyWithDuplicateCode() throws Exception {

        when(specialtyService.createSpecialty(any(Specialty.class)))
                .thenThrow(new DuplicateSpecialtyException("Specialty code already exists"));

        mockMvc.perform(post("/api/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
            {
                "code": "CARD",
                "name": "Cardiology"
            }
            """))
                .andExpect(status().isConflict());
    }

    // Verifies that a duplicate specialty name returns HTTP 409 Conflict.
    @Test
    void createSpecialtyWithDuplicateName() throws Exception {
        when(specialtyService.createSpecialty(any(Specialty.class)))
                .thenThrow(new DuplicateSpecialtyException("Specialty name already exists"));
        mockMvc.perform(post("/api/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
            {
                "code": "HEART",
                "name": "Cardiology"
            }
            """))
                .andExpect(status().isConflict());
    }
    // Verifies that a blank specialty name returns HTTP 400 Bad Request.
    @Test
    void createSpecialtyWithBlankName() throws Exception {
        mockMvc.perform(post("/api/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "code": "CARD",
                    "name": ""
                }
                """))
                .andExpect(status().isBadRequest());

        verify(specialtyService, never())
                .createSpecialty(any(Specialty.class));
    }
}

