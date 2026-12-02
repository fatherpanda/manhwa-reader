package com.fnthero.manhwa.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fnthero.manhwa.service.BookService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class BookController {

  private final BookService bookService;

  @PostMapping("/reload")
  public ResponseEntity<String> reloadFiles(@RequestParam("lib_idx") int libIdx) {
    bookService.starter(libIdx);
    return ResponseEntity.ok("File reload started");
  }
}
