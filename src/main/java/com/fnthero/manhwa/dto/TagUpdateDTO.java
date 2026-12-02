package com.fnthero.manhwa.dto;

import java.util.List;

import com.fnthero.manhwa.models.BookTag;

import lombok.Data;
import lombok.Getter;

@Getter
public class TagUpdateDTO {
  List<BookTag> tags;
  String category;
}
