package com.coderaah.medtrack.pharmacy.controller;

import com.coderaah.medtrack.pharmacy.dto.AddInventoryRequest;
import com.coderaah.medtrack.pharmacy.dto.InventoryMovementResponse;
import com.coderaah.medtrack.pharmacy.dto.InventoryResponse;
import com.coderaah.medtrack.pharmacy.dto.UpdateReorderLevelRequest;
import com.coderaah.medtrack.pharmacy.dto.AdjustInventoryRequest;

import com.coderaah.medtrack.pharmacy.service.InventoryService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/pharmacies")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/{pharmacyId}/inventory")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryResponse addInventory(
            @PathVariable Long pharmacyId,
            @Valid @RequestBody AddInventoryRequest request
            ){
        return inventoryService.addInventory(pharmacyId, request);

    }

    @GetMapping("/{pharmacyId}/inventory/{inventoryId}")
    public InventoryResponse getInventoryById(
            @PathVariable Long pharmacyId,
            @PathVariable Long inventoryId
    ) {
        return inventoryService.getInventoryById(pharmacyId, inventoryId);
    }

    @PatchMapping("/{pharmacyId}/inventory/{inventoryId}/reorder-level")
    public InventoryResponse updateReorderLevel(
            @PathVariable Long pharmacyId,
            @PathVariable Long inventoryId,
            @Valid @RequestBody UpdateReorderLevelRequest request
    ) {
        return inventoryService.updateReorderLevel(
                pharmacyId,
                inventoryId,
                request
        );
    }

    @GetMapping("/{pharmacyId}/inventory/{inventoryId}/movements")
    public List<InventoryMovementResponse> getInventoryMovements(
            @PathVariable Long pharmacyId,
            @PathVariable Long inventoryId
    ) {
        return inventoryService.getInventoryMovements(pharmacyId, inventoryId);
    }

    @GetMapping("/{pharmacyId}/inventory")
    public List<InventoryResponse> getAllInventory(
            @PathVariable Long pharmacyId
    ) {
        return inventoryService.getAllInventory(pharmacyId);
    }

    @GetMapping("/{pharmacyId}/inventory/low-stock")
    public List<InventoryResponse> getLowStockInventory(
            @PathVariable Long pharmacyId
    ) {
        return inventoryService.getLowStockInventory(pharmacyId);
    }

    @PostMapping("/{pharmacyId}/inventory/{inventoryId}/adjustments")
    public InventoryResponse adjustInventory(
            @PathVariable Long pharmacyId,
            @PathVariable Long inventoryId,
            @Valid @RequestBody AdjustInventoryRequest request
    ) {
        return inventoryService.adjustInventory(
                pharmacyId,
                inventoryId,
                request
        );
    }
}
