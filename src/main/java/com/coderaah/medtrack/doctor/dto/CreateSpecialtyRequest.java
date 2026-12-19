package com.coderaah.medtrack.doctor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateSpecialtyRequest {

    @NotBlank(message = "Specialty Code cannot be empty")
    @Size(max=100, message=" Specialty code is too long")
    private String code;

    @NotBlank(message="Specialty name cannot be empty")
    @Size(max=255, message="Specialty name is too long")
    private String name;

    // getters
    public String getCode(){
        return code;
    }
    public String getName() {
        return name;
    }

    //setters
    public void setCode(String code) {
        this.code = code;
    }
    public void setName(String name) {
        this.name = name;
    }
}
