package com.fnthero.manhwa.dto;

import lombok.Data;
import java.util.List;

@Data
public class UpdateBookOrderRequest {
    private int groupIdx;
    private List<String> bookCodes;
}
