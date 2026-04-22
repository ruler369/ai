package org.example.ai.platform.dashboard.dto;

import java.util.List;

public record DashboardOverviewResponse(int projectCount,
                                        int paperCount,
                                        int memberCount,
                                        int commentCount,
                                        int questionCount,
                                        List<RecentPaperItem> recentPapers,
                                        List<ActivityPoint> weeklyActivity,
                                        List<KeywordItem> keywordCloud) {

    public record RecentPaperItem(Long id, String title, String category, String originalFilename) {
    }

    public record ActivityPoint(String date, int readCount, int commentCount, int questionCount) {
    }

    public record KeywordItem(String term, int weight) {
    }
}