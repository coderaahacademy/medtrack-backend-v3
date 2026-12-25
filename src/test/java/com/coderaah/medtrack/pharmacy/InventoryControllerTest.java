package com.coderaah.medtrack.pharmacy;

import com.coderaah.medtrack.pharmacy.controller.InventoryController;
import com.coderaah.medtrack.pharmacy.dto.AdjustInventoryRequest;
import com.coderaah.medtrack.pharmacy.service.InventoryService;
import com.coderaah.medtrack.pharmacy.dto.InventoryResponse;
import com.coderaah.medtrack.pharmacy.dto.AddInventoryRequest;
import com.coderaah.medtrack.pharmacy.dto.UpdateReorderLevelRequest;
import com.coderaah.medtrack.pharmacy.dto.InventoryMovementResponse;
import com.coderaah.medtrack.pharmacy.domain.InventoryMovementType;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.BeforeEach;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTest {

    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private InventoryController inventoryController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(inventoryController)
                .build();
    }

    @Test
    void shouldReturnAllInventoryForPharmacy() throws Exception {

        InventoryResponse response = new InventoryResponse(
                1L,
                1L,
                1L,
                100,
                20,
                80,
                30,
                null,
                null
        );

        when(inventoryService.getAllInventory(1L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/pharmacies/1/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].quantityOnHand").value(100))
                .andExpect(jsonPath("$[0].quantityReserved").value(20))
                .andExpect(jsonPath("$[0].availableQuantity").value(80))
                .andExpect(jsonPath("$[0].reorderLevel").value(30));

        verify(inventoryService).getAllInventory(1L);
    }

    @Test
    void shouldReturnInventoryById() throws Exception {

        InventoryResponse response = new InventoryResponse(
                5L,
                1L,
                2L,
                150,
                30,
                120,
                40,
                null,
                null
        );

        when(inventoryService.getInventoryById(1L, 5L))
                .thenReturn(response);

        mockMvc.perform(get("/api/pharmacies/1/inventory/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.pharmacyId").value(1))
                .andExpect(jsonPath("$.medicationId").value(2))
                .andExpect(jsonPath("$.quantityOnHand").value(150))
                .andExpect(jsonPath("$.availableQuantity").value(120));

        verify(inventoryService).getInventoryById(1L, 5L);
    }

    @Test
    void shouldReturnLowStockInventory() throws Exception {

        InventoryResponse response = new InventoryResponse(
                3L,
                1L,
                2L,
                25,
                5,
                20,
                30,
                null,
                null
        );

        when(inventoryService.getLowStockInventory(1L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/pharmacies/1/inventory/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].quantityOnHand").value(25))
                .andExpect(jsonPath("$[0].quantityReserved").value(5))
                .andExpect(jsonPath("$[0].availableQuantity").value(20))
                .andExpect(jsonPath("$[0].reorderLevel").value(30));

        verify(inventoryService).getLowStockInventory(1L);
    }

    @Test
    void shouldAddInventory() throws Exception {

        InventoryResponse response = new InventoryResponse(
                5L,
                1L,
                2L,
                100,
                0,
                100,
                30,
                null,
                null
        );

        when(inventoryService.addInventory(eq(1L), any(AddInventoryRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/pharmacies/1/inventory")
                        .contentType("application/json")
                        .content("""
                            {
                                "medicationId": 2,
                                "quantityOnHand": 100,
                                "reorderLevel": 30
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.medicationId").value(2))
                .andExpect(jsonPath("$.quantityOnHand").value(100))
                .andExpect(jsonPath("$.quantityReserved").value(0))
                .andExpect(jsonPath("$.reorderLevel").value(30));

        verify(inventoryService).addInventory(
                eq(1L),
                any(AddInventoryRequest.class)
        );
    }

    @Test
    void shouldUpdateReorderLevel() throws Exception {

        InventoryResponse response = new InventoryResponse(
                5L,
                1L,
                2L,
                100,
                20,
                80,
                50,
                null,
                null
        );

        when(inventoryService.updateReorderLevel(
                eq(1L),
                eq(5L),
                any(UpdateReorderLevelRequest.class)
        )).thenReturn(response);

        mockMvc.perform(patch("/api/pharmacies/1/inventory/5/reorder-level")
                        .contentType("application/json")
                        .content("""
                            {
                                "reorderLevel": 50
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.reorderLevel").value(50))
                .andExpect(jsonPath("$.availableQuantity").value(80));

        verify(inventoryService).updateReorderLevel(
                eq(1L),
                eq(5L),
                any(UpdateReorderLevelRequest.class)
        );
    }

    @Test
    void shouldAdjustInventory() throws Exception {

        InventoryResponse response = new InventoryResponse(
                5L,
                1L,
                2L,
                120,
                20,
                100,
                30,
                null,
                null
        );

        when(inventoryService.adjustInventory(
                eq(1L),
                eq(5L),
                any(AdjustInventoryRequest.class)
        )).thenReturn(response);

        mockMvc.perform(post("/api/pharmacies/1/inventory/5/adjustments")
                        .contentType("application/json")
                        .content("""
                            {
                                "quantityDelta": 20,
                                "reason": "Physical stock correction"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.quantityOnHand").value(120))
                .andExpect(jsonPath("$.quantityReserved").value(20))
                .andExpect(jsonPath("$.availableQuantity").value(100));

        verify(inventoryService).adjustInventory(
                eq(1L),
                eq(5L),
                any(AdjustInventoryRequest.class)
        );
    }

    @Test
    void shouldReturnInventoryMovements() throws Exception {

        InventoryMovementResponse response = new InventoryMovementResponse(
                10L,
                InventoryMovementType.ADJUSTMENT,
                20,
                0,
                "Physical stock correction",
                null
        );

        when(inventoryService.getInventoryMovements(1L, 5L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/pharmacies/1/inventory/5/movements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].movementType").value("ADJUSTMENT"))
                .andExpect(jsonPath("$[0].onHandDelta").value(20))
                .andExpect(jsonPath("$[0].reservedDelta").value(0))
                .andExpect(jsonPath("$[0].reason")
                        .value("Physical stock correction"));

        verify(inventoryService).getInventoryMovements(1L, 5L);
    }

    @Test
    void shouldRejectInvalidAddInventoryRequest() throws Exception {

        mockMvc.perform(post("/api/pharmacies/1/inventory")
                        .contentType("application/json")
                        .content("""
                            {
                                "quantityOnHand": 100,
                                "reorderLevel": 30
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    void shouldRejectInvalidAdjustmentRequest() throws Exception {

        mockMvc.perform(post("/api/pharmacies/1/inventory/5/adjustments")
                        .contentType("application/json")
                        .content("""
                        {
                            "quantityDelta": 10,
                            "reason": "   "
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    void shouldAcceptAdjustmentReasonWith255Characters() throws Exception {

        InventoryResponse response = new InventoryResponse(
                5L,
                1L,
                2L,
                120,
                20,
                100,
                30,
                null,
                null
        );

        when(inventoryService.adjustInventory(
                eq(1L),
                eq(5L),
                any(AdjustInventoryRequest.class)
        )).thenReturn(response);

        String reason = "A".repeat(255);

        mockMvc.perform(post("/api/pharmacies/1/inventory/5/adjustments")
                .contentType("application/json")
                .content("""
                        {
                            "quantityDelta": 20,
                            "reason": "%s"
                        }
                        """.formatted(reason)))
                .andExpect(status().isOk());

        verify(inventoryService).adjustInventory(
                eq(1L),
                eq(5L),
                any(AdjustInventoryRequest.class)
        );
    }

    @Test
    void shouldRejectAdjustmentReasonWithMoreThan255Characters() throws Exception {
        String reason = "A".repeat(256);

        mockMvc.perform(post("/api/pharmacies/1/inventory/5/adjustments")
                        .contentType("application/json")
                        .content("""
                    {
                        "quantityDelta": 20,
                        "reason": "%s"
                    }
                    """.formatted(reason)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

}