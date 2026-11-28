package com.coderaah.medtrack.doctor.dto;

public class CreateSpecialtyRequest {
    private String code;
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
