package com.coderaah.medtrack.pharmacy.controller;

import com.coderaah.medtrack.pharmacy.dto.AddInventoryRequest;
import com.coderaah.medtrack.pharmacy.dto.InventoryResponse;
import com.coderaah.medtrack.pharmacy.service.InventoryService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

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
}
