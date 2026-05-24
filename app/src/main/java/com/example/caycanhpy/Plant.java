package com.example.caycanhpy;

import com.google.gson.annotations.SerializedName;

public class Plant {
    @SerializedName("name")
    private String name;
    @SerializedName("accuracy")
    private String accuracy;
    @SerializedName("description")
    private String description;
    @SerializedName("care_instructions")
    private String careInstructions;

    public Plant(){}

    public Plant(String name, String accuracy, String description, String careInstructions) {
        this.name = name;
        this.accuracy = accuracy;
        this.description = description;
        this.careInstructions = careInstructions;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAccuracy() {
        return accuracy;
    }

    public void setAccuracy(String accuracy) {
        this.accuracy = accuracy;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCareInstructions() {
        return careInstructions;
    }

    public void setCareInstructions(String careInstructions) {
        this.careInstructions = careInstructions;
    }
}
