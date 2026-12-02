package com.fnthero.manhwa.controller;

import com.fnthero.manhwa.models.BookGroup;
import com.fnthero.manhwa.dto.AddBookToGroupRequest;
import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.dto.UpdateBookOrderRequest;
import com.fnthero.manhwa.service.BookGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/group")
public class BookGroupController {

    private final BookGroupService bookGroupService;

    @GetMapping("/list")
    public ResponseEntity<List<BookGroup>> getGroups() {
        return ResponseEntity.ok(bookGroupService.findAll());
    }

    @GetMapping("/{groupIdx}")
    public ResponseEntity<com.fnthero.manhwa.dto.BookGroupDTO> getGroup(@PathVariable int groupIdx) {
        return bookGroupService.getGroupDetail(groupIdx)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{groupIdx}/books")
    public ResponseEntity<List<BookDTO>> getGroupBooks(@PathVariable int groupIdx) {
        return ResponseEntity.ok(bookGroupService.findBooksByGroup(groupIdx));
    }

    @GetMapping("/book/{bookCode}")
    public ResponseEntity<com.fnthero.manhwa.dto.BookGroupDTO> getGroupByBookCode(@PathVariable String bookCode) {
        return bookGroupService.getGroupDetailByBookCode(bookCode)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/book/{bookCode}/books")
    public ResponseEntity<List<BookDTO>> getGroupBooksByBookCode(@PathVariable String bookCode) {
        return ResponseEntity.ok(bookGroupService.findBooksByBookCode(bookCode));
    }

    @PostMapping("/create")
    public ResponseEntity<BookGroup> createGroup(@RequestBody Map<String, String> params) {
        String name = params.get("name");
        String description = params.get("description");
        return ResponseEntity.ok(bookGroupService.createGroup(name, description));
    }

    @PostMapping("/update")
    public ResponseEntity<BookGroup> updateGroup(@RequestBody BookGroup group) {
        return ResponseEntity.ok(bookGroupService.updateGroup(group));
    }

    @PostMapping("/add-book")
    public ResponseEntity<Void> addBookToGroup(@RequestBody AddBookToGroupRequest request) {
        bookGroupService.addBookToGroup(request.getGroupIdx(), request.getBookCode());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/remove-book")
    public ResponseEntity<Void> removeBookFromGroup(@RequestBody Map<String, String> params) {
        String bookCode = params.get("bookCode");
        bookGroupService.removeBookFromGroup(bookCode);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{groupIdx}")
    public ResponseEntity<Void> deleteGroup(@PathVariable int groupIdx) {
        bookGroupService.deleteGroup(groupIdx);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/update-order")
    public ResponseEntity<Void> updateBookOrder(@RequestBody UpdateBookOrderRequest request) {
        bookGroupService.updateBookOrder(request.getGroupIdx(), request.getBookCodes());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{groupIdx}/add-tag")
    public ResponseEntity<Void> addGroupTag(@PathVariable int groupIdx, @RequestBody Map<String, String> params) {
        String tagName = params.get("tagName");
        String tagValue = params.get("tagValue");
        bookGroupService.addGroupTag(groupIdx, tagName, tagValue);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{groupIdx}/remove-tag")
    public ResponseEntity<Void> removeGroupTag(@PathVariable int groupIdx, @RequestBody Map<String, String> params) {
        String tagValue = params.get("tagValue");
        bookGroupService.removeGroupTag(groupIdx, tagValue);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/add-individual-tag")
    public ResponseEntity<Void> addIndividualTag(@RequestBody Map<String, String> params) {
        String bookCode = params.get("bookCode");
        String tagName = params.get("tagName");
        String tagValue = params.get("tagValue");
        bookGroupService.addIndividualTag(bookCode, tagName, tagValue);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/remove-individual-tag")
    public ResponseEntity<Void> removeIndividualTag(@RequestBody Map<String, String> params) {
        String bookCode = params.get("bookCode");
        String tagValue = params.get("tagValue");
        bookGroupService.removeIndividualTag(bookCode, tagValue);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/migration")
    public ResponseEntity<String> runMigration() {
        bookGroupService.migration();
        return ResponseEntity.ok("Migration started successfully");
    }
}
