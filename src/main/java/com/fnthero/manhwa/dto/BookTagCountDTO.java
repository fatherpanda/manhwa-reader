package com.fnthero.manhwa.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class BookTagCountDTO {
    private String tagName;
    private String tagValue;
    private long count;
}
