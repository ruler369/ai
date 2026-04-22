package org.example.ai.platform.dashboard.service;

import org.example.ai.platform.activity.mapper.ResearchActivityMapper;
import org.example.ai.platform.activity.model.ActivityDateCount;
import org.example.ai.platform.assistant.service.ResearchTextAnalyzer;
import org.example.ai.platform.comment.mapper.PaperCommentMapper;
import org.example.ai.platform.dashboard.dto.DashboardOverviewResponse;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.paper.model.PaperEntity;
import org.example.ai.platform.project.mapper.ProjectMemberMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final ProjectMemberMapper projectMemberMapper;
    private final PaperMapper paperMapper;
    private final PaperCommentMapper paperCommentMapper;
    private final ResearchActivityMapper researchActivityMapper;

    public DashboardService(ProjectMemberMapper projectMemberMapper,
                            PaperMapper paperMapper,
                            PaperCommentMapper paperCommentMapper,
                            ResearchActivityMapper researchActivityMapper) {
        this.projectMemberMapper = projectMemberMapper;
        this.paperMapper = paperMapper;
        this.paperCommentMapper = paperCommentMapper;
        this.researchActivityMapper = researchActivityMapper;
    }

    public DashboardOverviewResponse overview(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(6);
        LocalDateTime since = startDate.atStartOfDay();

        Map<LocalDate, Integer> readCounts = toMap(researchActivityMapper.findViewCounts(userId, since));
        Map<LocalDate, Integer> commentCounts = toMap(researchActivityMapper.findCommentCounts(userId, since));
        Map<LocalDate, Integer> questionCounts = toMap(researchActivityMapper.findQuestionCounts(userId, since));
        List<PaperEntity> allPapers = paperMapper.findAllForUser(userId);

        return new DashboardOverviewResponse(
                projectMemberMapper.countProjectsForUser(userId),
                paperMapper.countForUser(userId),
                projectMemberMapper.countMembersAcrossUserProjects(userId),
                paperCommentMapper.countForUser(userId),
                researchActivityMapper.countQuestionsForUser(userId),
                paperMapper.findRecentForUser(userId).stream()
                        .map(paper -> new DashboardOverviewResponse.RecentPaperItem(
                                paper.getId(),
                                paper.getTitle(),
                                paper.getCategory(),
                                paper.getOriginalFilename()
                        ))
                        .toList(),
                buildWeeklyActivity(startDate, today, readCounts, commentCounts, questionCounts),
                buildKeywordCloud(allPapers)
        );
    }

    private Map<LocalDate, Integer> toMap(List<ActivityDateCount> rows) {
        Map<LocalDate, Integer> counts = new HashMap<>();
        for (ActivityDateCount row : rows) {
            counts.put(row.getActivityDate(), row.getTotalCount());
        }
        return counts;
    }

    private List<DashboardOverviewResponse.ActivityPoint> buildWeeklyActivity(LocalDate startDate,
                                                                              LocalDate endDate,
                                                                              Map<LocalDate, Integer> readCounts,
                                                                              Map<LocalDate, Integer> commentCounts,
                                                                              Map<LocalDate, Integer> questionCounts) {
        java.util.ArrayList<DashboardOverviewResponse.ActivityPoint> points = new java.util.ArrayList<>();
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            points.add(new DashboardOverviewResponse.ActivityPoint(
                    cursor.toString(),
                    readCounts.getOrDefault(cursor, 0),
                    commentCounts.getOrDefault(cursor, 0),
                    questionCounts.getOrDefault(cursor, 0)
            ));
            cursor = cursor.plusDays(1);
        }
        return points;
    }

    private List<DashboardOverviewResponse.KeywordItem> buildKeywordCloud(List<PaperEntity> papers) {
        Map<String, Long> counts = papers.stream()
                .flatMap(paper -> ResearchTextAnalyzer.extractKeywords(
                        paper.getTitle(),
                        paper.getCategory(),
                        paper.getContentText(),
                        6
                ).stream())
                .collect(Collectors.groupingBy(keyword -> keyword, Collectors.counting()));

        List<DashboardOverviewResponse.KeywordItem> items = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .limit(12)
                .map(entry -> new DashboardOverviewResponse.KeywordItem(entry.getKey(), entry.getValue().intValue()))
                .toList();

        return items.isEmpty() ? List.of(new DashboardOverviewResponse.KeywordItem("research", 1)) : items;
    }
}