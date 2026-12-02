package com.fnthero.manhwa.dto;

import com.fnthero.manhwa.models.BookLibrary;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class BookLibaryDTO {
    private List<BookLibrary> bookLibraryList;
    private List<Map<String, String>> tagList;
    private List<BookTagCountDTO> tagCountList;
}
