package com.fnthero.manhwa.controller;

import com.fnthero.manhwa.dto.TagUpdateDTO;
import com.fnthero.manhwa.models.BookTag;
import com.fnthero.manhwa.models.ResponseMessage;
import com.fnthero.manhwa.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tags")
@ResponseBody
public class TagController {

  @Autowired
  private TagService tagService;

  @GetMapping
  public ResponseEntity<List<String>> getAllTags() {
    return ResponseEntity.ok(tagService.getAllTags());
  }

  // @PostMapping
  // public ResponseEntity<String> createTag(@RequestBody String tagName,
  // @RequestParam String bookCode) {
  // return ResponseEntity.ok(tagService.createTag(tagName, bookCode));
  // }

  @PostMapping
  public ResponseEntity<String> updateTag(@RequestBody Map<String, String> params) {
    return ResponseEntity.ok(tagService.updateTag(params));
  }

  // @PostMapping("/update-name")
  // public ResponseEntity<String> updateTagName(@RequestBody List<BookTag>
  // bookTags, @RequestParam String newTagName) {
  // // return ResponseEntity.ok(tagService.updateTagName(params));
  // return ResponseEntity.ok(tagService.updateTagName(bookTags, newTagName));
  // }

  @DeleteMapping("/delete")
  public ResponseEntity<Object> deleteTag(@RequestBody List<BookTag> bookTags) {
    tagService.deleteTags(bookTags);
    return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, ""));
  }

  @PostMapping("/merge")
  public ResponseEntity<String> mergeTags(@RequestBody List<BookTag> tagNames) {
    return ResponseEntity.ok(tagService.mergeTags(tagNames));
  }

  @PostMapping("/category")
  public ResponseEntity<String> assignCategory(@RequestBody TagUpdateDTO tagUpdateDTO) {
    return ResponseEntity.ok(tagService.assignCategory(tagUpdateDTO.getTags(), tagUpdateDTO.getCategory()));
  }
}