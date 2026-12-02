package com.fnthero.manhwa.dto;

import com.fnthero.manhwa.models.BookGroup;
import com.fnthero.manhwa.models.BookTag;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BookGroupDTO {
    private BookGroup group;
    private List<BookTag> tags;
}
