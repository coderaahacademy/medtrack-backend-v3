package com.coderaah.medtrack.pharmacy.controller;
import com.coderaah.medtrack.pharmacy.service.PharmacyService;
import com.coderaah.medtrack.pharmacy.dto.PharmacyRequest;
import com.coderaah.medtrack.pharmacy.dto.PharmacyResponse;
import com.coderaah.medtrack.pharmacy.dto.PharmacyStatusRequest;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;




@RestController
@RequestMapping("/api/pharmacies")

public class PharmacyController {

    private final PharmacyService pharmacyService;

    public PharmacyController(PharmacyService pharmacyService) {
        this.pharmacyService = pharmacyService;
    }

    @PostMapping
    public ResponseEntity<PharmacyResponse> createPharmacy(
            @Valid @RequestBody PharmacyRequest request){

        return ResponseEntity.status(
                HttpStatus.CREATED)
                .body(pharmacyService.createPharmacy(request));
    }

    @GetMapping
    public ResponseEntity<List<PharmacyResponse>> getAllPharmacies(){

        return ResponseEntity.ok(pharmacyService.getAllPharmacies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PharmacyResponse> getPharmacyById(
            @PathVariable Long id){
        return ResponseEntity.ok(pharmacyService.getPharmacyById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PharmacyResponse> updatePharmacy(
            @PathVariable Long id,
            @Valid @RequestBody PharmacyRequest request) {

            return ResponseEntity.ok(
                    pharmacyService.updatePharmacy(id, request)
            );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<PharmacyResponse> updatePharmacyStatus(
            @PathVariable Long id,
            @Valid @RequestBody PharmacyStatusRequest request) {

        return ResponseEntity.ok(
                pharmacyService.updatePharmacyStatus(id, request)
        );
    }


}
