package com.fnthero.manhwa.dto;

import lombok.Data;

@Data
public class AddBookToGroupRequest {
    private int groupIdx;
    private String bookCode;
}
