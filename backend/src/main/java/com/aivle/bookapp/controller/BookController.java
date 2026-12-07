package com.aivle.bookapp.controller;

import com.aivle.bookapp.auth.LoginUser;
import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.dto.BookUpdateRequest;
import com.aivle.bookapp.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    // BOOK-01 목록 조회
    @GetMapping
    public List<Book> getBooks() {
        return bookService.findAll();
    }

    // BOOK-02 상세 조회
    @GetMapping("/{id}")
    public Book getBook(@PathVariable Long id) {
        return bookService.findById(id);
    }

    // BOOK-03 등록
    @PostMapping
    public ResponseEntity<Book> createBook(@LoginUser String userId,
                                           @Valid @RequestBody Book book) {

        Book saved = bookService.create(book, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // BOOK-04 부분 수정 + AI 표지 저장
    @PatchMapping("/{id}")
    public Book updateBook(
            @LoginUser String userId,
            @PathVariable Long id,
            @Valid @RequestBody BookUpdateRequest request) {

        return bookService.update(id, request, userId);
    }

    // BOOK-05 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@LoginUser String userId,
                                           @PathVariable Long id) {

        bookService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }
}
