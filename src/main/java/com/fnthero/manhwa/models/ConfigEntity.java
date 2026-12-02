package com.fnthero.manhwa.models;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class ConfigEntity {
    @Id
    private int idx;
    private boolean isAdmin;
}
