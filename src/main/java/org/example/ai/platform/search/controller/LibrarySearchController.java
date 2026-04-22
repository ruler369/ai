package org.example.ai.platform.search.controller;

import jakarta.validation.Valid;
import org.example.ai.platform.search.dto.LibrarySearchRequest;
import org.example.ai.platform.search.dto.LibrarySearchResponse;
import org.example.ai.platform.search.service.LibrarySearchService;
import org.example.ai.platform.security.SecurityUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class LibrarySearchController {

    private final LibrarySearchService librarySearchService;
    private final SecurityUtils securityUtils;

    public LibrarySearchController(LibrarySearchService librarySearchService, SecurityUtils securityUtils) {
        this.librarySearchService = librarySearchService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/library")
    public LibrarySearchResponse search(@Valid @RequestBody LibrarySearchRequest request) {
        return librarySearchService.search(securityUtils.currentUserId(), request.query());
    }
}