package com.alexwebcoder.pcshop.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** The label of a spec key (e.g. {@code vram} is "Video memory"), shared by every product that has it. */
@Entity
public class SpecDefinition {

    @Id
    private String key;

    private String labelDe;

    private String labelEn;

    protected SpecDefinition() {
    }

    public String getKey() {
        return key;
    }

    public String getLabelDe() {
        return labelDe;
    }

    public String getLabelEn() {
        return labelEn;
    }
}
