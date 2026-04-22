package org.example.ai.platform.paper.service;

import org.example.ai.platform.activity.mapper.ResearchActivityMapper;
import org.example.ai.platform.paper.dto.PaperResponse;
import org.example.ai.platform.paper.dto.UpdatePaperRequest;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.paper.model.PaperEntity;
import org.example.ai.platform.project.service.ProjectService;
import org.example.ai.platform.storage.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class PaperService {

    private final PaperMapper paperMapper;
    private final ProjectService projectService;
    private final FileStorageService fileStorageService;
    private final ResearchActivityMapper researchActivityMapper;

    public PaperService(PaperMapper paperMapper,
                        ProjectService projectService,
                        FileStorageService fileStorageService,
                        ResearchActivityMapper researchActivityMapper) {
        this.paperMapper = paperMapper;
        this.projectService = projectService;
        this.fileStorageService = fileStorageService;
        this.researchActivityMapper = researchActivityMapper;
    }

    public List<PaperResponse> list(Long projectId, Long userId, String keyword, String category) {
        projectService.assertMembership(projectId, userId);
        return paperMapper.findByProjectId(projectId, keyword, category).stream().map(PaperResponse::from).toList();
    }

    public PaperResponse upload(Long projectId,
                                Long userId,
                                MultipartFile file,
                                String title,
                                String category,
                                String authorsText) {
        projectService.assertMembership(projectId, userId);
        FileStorageService.StoredFile storedFile = fileStorageService.store("papers", file);

        PaperEntity paper = new PaperEntity();
        paper.setProjectId(projectId);
        paper.setTitle(StringUtils.hasText(title) ? title : defaultTitle(file.getOriginalFilename()));
        paper.setCategory(category);
        paper.setAuthorsText(authorsText);
        paper.setOriginalFilename(file.getOriginalFilename());
        paper.setStoragePath(storedFile.relativePath());
        paper.setMediaType(file.getContentType());
        paper.setFileSize(file.getSize());
        paper.setUploadedBy(userId);
        paper.setContentText(extractPreviewText(file));
        paperMapper.insert(paper);
        return PaperResponse.from(paperMapper.findById(paper.getId()));
    }

    public PaperResponse update(Long projectId, Long paperId, Long userId, UpdatePaperRequest request) {
        PaperEntity paper = requirePaper(projectId, paperId, userId);
        paper.setTitle(StringUtils.hasText(request.title()) ? request.title() : paper.getTitle());
        paper.setCategory(request.category());
        paper.setAuthorsText(request.authorsText());
        paperMapper.updateMetadata(paper);
        return PaperResponse.from(paperMapper.findById(paperId));
    }

    public void delete(Long projectId, Long paperId, Long userId) {
        PaperEntity paper = requirePaper(projectId, paperId, userId);
        paperMapper.deleteById(paperId);
        if (paper.getStoragePath() != null) {
            fileStorageService.deleteIfExists(paper.getStoragePath());
        }
    }

    public PaperResponse get(Long projectId, Long paperId, Long userId) {
        PaperEntity paper = requirePaper(projectId, paperId, userId);
        researchActivityMapper.insertPaperView(projectId, paperId, userId);
        return PaperResponse.from(paper);
    }

    public Resource download(Long projectId, Long paperId, Long userId) {
        return fileStorageService.load(requirePaper(projectId, paperId, userId).getStoragePath());
    }

    public MediaType mediaType(Long projectId, Long paperId, Long userId) {
        String contentType = requirePaper(projectId, paperId, userId).getMediaType();
        if (!StringUtils.hasText(contentType)) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        return MediaType.parseMediaType(contentType);
    }

    public PaperEntity requirePaper(Long projectId, Long paperId, Long userId) {
        projectService.assertMembership(projectId, userId);
        PaperEntity paper = paperMapper.findById(paperId);
        if (paper == null || paper.getProjectId() == null || !paper.getProjectId().equals(projectId)) {
            throw new ResponseStatusException(NOT_FOUND, "Paper not found");
        }
        return paper;
    }

    private String defaultTitle(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "Untitled Paper";
        }
        int dot = originalFilename.lastIndexOf('.');
        return dot > 0 ? originalFilename.substring(0, dot) : originalFilename;
    }

    private String extractPreviewText(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null) {
            return null;
        }
        if (contentType.contains("markdown") || contentType.startsWith(MediaType.TEXT_PLAIN_VALUE)) {
            try {
                return new String(file.getBytes(), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                throw new IllegalStateException("Failed to read uploaded text file", exception);
            }
        }
        return null;
    }
}