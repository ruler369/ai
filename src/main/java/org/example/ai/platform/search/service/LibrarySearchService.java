package org.example.ai.platform.search.service;

import org.example.ai.platform.activity.mapper.ResearchActivityMapper;
import org.example.ai.platform.assistant.service.ResearchTextAnalyzer;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.paper.model.PaperEntity;
import org.example.ai.platform.project.mapper.ProjectMapper;
import org.example.ai.platform.project.model.ProjectEntity;
import org.example.ai.platform.search.dto.LibrarySearchResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class LibrarySearchService {

    private final PaperMapper paperMapper;
    private final ProjectMapper projectMapper;
    private final ResearchActivityMapper researchActivityMapper;

    public LibrarySearchService(PaperMapper paperMapper,
                                ProjectMapper projectMapper,
                                ResearchActivityMapper researchActivityMapper) {
        this.paperMapper = paperMapper;
        this.projectMapper = projectMapper;
        this.researchActivityMapper = researchActivityMapper;
    }

    public LibrarySearchResponse search(Long userId, String rawQuery) {
        if (!StringUtils.hasText(rawQuery)) {
            throw new ResponseStatusException(BAD_REQUEST, "Query must not be blank");
        }

        String query = rawQuery.trim();
        Map<Long, String> projectNames = projectMapper.findByUserId(userId).stream()
                .collect(Collectors.toMap(ProjectEntity::getId, ProjectEntity::getName));

        List<LibrarySearchResponse.ResultItem> results = new ArrayList<>();
        for (PaperEntity paper : paperMapper.findAllForUser(userId)) {
            List<ResearchTextAnalyzer.Passage> passages = ResearchTextAnalyzer.splitPassages(
                    ResearchTextAnalyzer.buildSource(paper.getContentText(), paper.getAbstractText(), paper.getTitle(), paper.getCategory(), paper.getAuthorsText())
            );
            List<ResearchTextAnalyzer.Passage> rankedPassages = passages.stream()
                    .filter(passage -> ResearchTextAnalyzer.score(query, passage.text()) > 0)
                    .sorted((left, right) -> Integer.compare(
                            ResearchTextAnalyzer.score(query, right.text()),
                            ResearchTextAnalyzer.score(query, left.text())
                    ))
                    .limit(2)
                    .toList();

            int paperScore = Math.max(
                    ResearchTextAnalyzer.score(query, ResearchTextAnalyzer.buildSource(paper.getTitle(), paper.getCategory(), paper.getAuthorsText())),
                    rankedPassages.isEmpty() ? 0 : ResearchTextAnalyzer.score(query, rankedPassages.get(0).text())
            );

            if (paperScore <= 0) {
                continue;
            }

            researchActivityMapper.insertQuestionEvent(paper.getProjectId(), paper.getId(), userId, "library-search", query);

            String snippet = rankedPassages.isEmpty()
                    ? ResearchTextAnalyzer.excerpt(ResearchTextAnalyzer.buildSource(paper.getTitle(), paper.getCategory(), paper.getAuthorsText()), 160)
                    : ResearchTextAnalyzer.excerpt(rankedPassages.get(0).text(), 160);

            List<LibrarySearchResponse.Citation> citations = rankedPassages.isEmpty()
                    ? List.of(new LibrarySearchResponse.Citation(1, "paragraph 1", snippet))
                    : rankedPassages.stream()
                    .map(passage -> new LibrarySearchResponse.Citation(1, passage.locator(), ResearchTextAnalyzer.excerpt(passage.text(), 140)))
                    .toList();

            results.add(new LibrarySearchResponse.ResultItem(
                    paper.getProjectId(),
                    projectNames.getOrDefault(paper.getProjectId(), "Project " + paper.getProjectId()),
                    paper.getId(),
                    paper.getTitle(),
                    paperScore,
                    snippet,
                    citations
            ));
        }

        List<LibrarySearchResponse.ResultItem> sorted = results.stream()
                .sorted((left, right) -> Integer.compare(right.score(), left.score()))
                .limit(8)
                .toList();

        return new LibrarySearchResponse(query, sorted);
    }
}