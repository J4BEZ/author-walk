package com.aivle.bookapp.controller;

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
    public ResponseEntity<Book> createBook(@Valid @RequestBody Book book) {
        // Book saved = bookService.create(book);
        // TODO: 테스트용 임시 userId, 인증 연동 후 제거
        Book saved = bookService.create(book, "admin");
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // BOOK-04 부분 수정 + AI 표지 저장
    @PatchMapping("/{id}")
    public Book updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookUpdateRequest request) {
        // return bookService.update(id, book);
        // TODO: 테스트용 임시 userId, 인증 연동 후 제거
        return bookService.update(id, request, "admin");
    }

    // BOOK-05 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        // bookService.delete(id);
        // TODO: 테스트용 임시 userId, 인증 연동 후 제거
        bookService.delete(id, "admin");
        return ResponseEntity.noContent().build();
    }
}
