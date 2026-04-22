package org.example.ai.platform.activity.model;

import java.time.LocalDate;

public class ActivityDateCount {

    private LocalDate activityDate;
    private int totalCount;

    public LocalDate getActivityDate() { return activityDate; }
    public void setActivityDate(LocalDate activityDate) { this.activityDate = activityDate; }
    public int getTotalCount() { return totalCount; }
    public void setTotalCount(int totalCount) { this.totalCount = totalCount; }
}