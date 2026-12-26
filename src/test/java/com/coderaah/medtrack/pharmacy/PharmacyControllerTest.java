package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.pharmacy.controller.PharmacyController;
import com.coderaah.medtrack.pharmacy.service.PharmacyService;
import com.coderaah.medtrack.pharmacy.dto.PharmacyRequest;
import com.coderaah.medtrack.pharmacy.dto.PharmacyResponse;
import com.coderaah.medtrack.pharmacy.dto.PharmacyStatusRequest;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@ExtendWith(MockitoExtension.class)
class PharmacyControllerTest {

    @Mock
    private PharmacyService pharmacyService;

    @InjectMocks
    private PharmacyController pharmacyController;

    private MockMvc mockMvc;

    private PharmacyResponse sampleResponse;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(pharmacyController)
                .build();

        sampleResponse = new PharmacyResponse(
                1L,
                true,
                null,
                null,
                "Mehr Pharmacy",
                "LIC-1001",
                "mehr@example.com",
                "09123456789",
                "Valiasr Street",
                "Tehran",
                "1234567890",
                "Iran"
        );
    }

    @Test
    void shouldCreatePharmacy() throws Exception {

        PharmacyRequest request = new PharmacyRequest(
                "Mehr Pharmacy",
                "LIC-1001",
                "09123456789",
                "mehr@example.com",
                "Valiasr Street",
                "Tehran",
                "1234567890",
                "Iran"
        );

        when(pharmacyService.createPharmacy(any(PharmacyRequest.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/api/pharmacies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "name": "Mehr Pharmacy",
                    "licenseNumber": "LIC-1001",
                    "phone": "09123456789",
                    "email": "mehr@example.com",
                    "street": "Valiasr Street",
                    "city": "Tehran",
                    "postalCode": "1234567890",
                    "country": "Iran"
                }
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mehr Pharmacy"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-1001"));

        verify(pharmacyService, times(1))
                .createPharmacy(any(PharmacyRequest.class));
    }

    @Test
    void shouldGetAllPharmacies() throws Exception {

        List<PharmacyResponse> pharmacies = List.of(sampleResponse);

        when(pharmacyService.getAllPharmacies())
                .thenReturn(pharmacies);

        mockMvc.perform(get("/api/pharmacies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Mehr Pharmacy"))
                .andExpect(jsonPath("$[0].licenseNumber").value("LIC-1001"));

        verify(pharmacyService, times(1)).getAllPharmacies();

    }

    @Test
    void shouldGetPharmacyById() throws Exception {

        when(pharmacyService.getPharmacyById(1L))
        .thenReturn(sampleResponse);

        mockMvc.perform(get("/api/pharmacies/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Mehr Pharmacy"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-1001"));

        verify(pharmacyService, times(1)).getPharmacyById(1L);
    }

    @Test
    void shouldUpdatePharmacy() throws Exception {

        PharmacyRequest request = new PharmacyRequest(
                "Mehr Pharmacy Updated",
                "LIC-1001",
                "09111111111",
                "updated@example.com",
                "Azadi Street",
                "Tehran",
                "1111111111",
                "Iran"
        );

        when(pharmacyService.updatePharmacy(
                eq(1L),
                any(PharmacyRequest.class)
        )).thenReturn(new PharmacyResponse(
                1L,
                true,
                null,
                null,
                "Mehr Pharmacy Updated",
                "LIC-1001",
                "updated@example.com",
                "09111111111",
                "Azadi Street",
                "Tehran",
                "1111111111",
                "Iran"
        ));

        mockMvc.perform(put("/api/pharmacies/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "name": "Mehr Pharmacy Updated",
                    "licenseNumber": "LIC-1001",
                    "phone": "09111111111",
                    "email": "updated@example.com",
                    "street": "Azadi Street",
                    "city": "Tehran",
                    "postalCode": "1111111111",
                    "country": "Iran"
                }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mehr Pharmacy Updated"))
                .andExpect(jsonPath("$.email").value("updated@example.com"));

        verify(pharmacyService, times(1))
                .updatePharmacy(eq(1L), any(PharmacyRequest.class));
    }

    @Test
    void shouldDeactivatePharmacy() throws Exception {

        when(pharmacyService.updatePharmacyStatus(
                eq(1L),
                any(PharmacyStatusRequest.class)
        )).thenReturn(new PharmacyResponse(
                1L, false, null, null,
                "Mehr Pharmacy", "LIC-1001", "mehr@example.com",
                "09123456789", "Valiasr Street", "Tehran",
                "1234567890", "Iran"
        ));

        mockMvc.perform(patch("/api/pharmacies/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "active": false
                }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void shouldActivatePharmacy() throws Exception {

        when(pharmacyService.updatePharmacyStatus(
                eq(1L),
                any(PharmacyStatusRequest.class)
        )).thenReturn(new PharmacyResponse(
                1L, true, null, null,
                "Mehr Pharmacy", "LIC-1001", "mehr@example.com",
                "09123456789", "Valiasr Street", "Tehran",
                "1234567890", "Iran"
        ));

        mockMvc.perform(patch("/api/pharmacies/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""  
                        {
                            "active": true
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        verify(pharmacyService, times(1))
                .updatePharmacyStatus(
                        eq(1L),
                        any(PharmacyStatusRequest.class)
                );
    }
}

