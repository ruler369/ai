package org.example.ai.platform.paper.controller;

import org.example.ai.platform.paper.dto.PaperResponse;
import org.example.ai.platform.paper.dto.UpdatePaperRequest;
import org.example.ai.platform.paper.service.PaperService;
import org.example.ai.platform.security.SecurityUtils;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/papers")
public class PaperController {

    private final PaperService paperService;
    private final SecurityUtils securityUtils;

    public PaperController(PaperService paperService, SecurityUtils securityUtils) {
        this.paperService = paperService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public List<PaperResponse> list(@PathVariable Long projectId,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String category) {
        return paperService.list(projectId, securityUtils.currentUserId(), keyword, category);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PaperResponse upload(@PathVariable Long projectId,
                                @RequestParam("file") MultipartFile file,
                                @RequestParam(required = false) String title,
                                @RequestParam(required = false) String category,
                                @RequestParam(required = false) String authorsText) {
        return paperService.upload(projectId, securityUtils.currentUserId(), file, title, category, authorsText);
    }

    @GetMapping("/{paperId}")
    public PaperResponse get(@PathVariable Long projectId, @PathVariable Long paperId) {
        return paperService.get(projectId, paperId, securityUtils.currentUserId());
    }

    @GetMapping("/{paperId}/file")
    public ResponseEntity<Resource> download(@PathVariable Long projectId, @PathVariable Long paperId) {
        PaperResponse paper = paperService.get(projectId, paperId, securityUtils.currentUserId());
        Resource resource = paperService.download(projectId, paperId, securityUtils.currentUserId());
        String filename = paper.originalFilename() != null ? paper.originalFilename() : "download";
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        String disposition = "inline; filename=\"" + encodedFilename + "\"; filename*=UTF-8''" + encodedFilename;
        return ResponseEntity.ok()
                .contentType(paperService.mediaType(projectId, paperId, securityUtils.currentUserId()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(resource);
    }

    @PatchMapping("/{paperId}")
    public PaperResponse update(@PathVariable Long projectId,
                                @PathVariable Long paperId,
                                @org.springframework.web.bind.annotation.RequestBody UpdatePaperRequest request) {
        return paperService.update(projectId, paperId, securityUtils.currentUserId(), request);
    }

    @DeleteMapping("/{paperId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long projectId, @PathVariable Long paperId) {
        paperService.delete(projectId, paperId, securityUtils.currentUserId());
    }
}