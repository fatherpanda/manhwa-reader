package com.fnthero.manhwa.models;

import com.fnthero.manhwa.models.id.BookStatusId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class BookStatus {
  @Id
  private BookStatusId bookStatusId;
  private String readType = "rtl";
  private int pageSize = 2;
  private boolean isFirstBookCover = true;

}
