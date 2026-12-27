package edu.campusone.model;

import java.time.LocalDateTime;

/** Campus announcement targeted at one or more portals. */
public class Announcement {
    private int id;
    private String title;
    private String body;
    private String audience;
    private String priority;
    private boolean pinned;
    private Integer postedBy;
    private String postedByName;
    private LocalDateTime createdAt;

    public String getAudienceLabel() {
        if (audience == null) {
            return "Everyone";
        }
        switch (audience) {
            case "STUDENTS":
                return "Students";
            case "TEACHERS":
                return "Faculty";
            case "ADMINS":
                return "Administrators";
            default:
                return "Everyone";
        }
    }

    public String getPriorityLabel() {
        if (priority == null) {
            return "Normal";
        }
        switch (priority) {
            case "URGENT":
                return "Urgent";
            case "IMPORTANT":
                return "Important";
            default:
                return "Normal";
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public Integer getPostedBy() {
        return postedBy;
    }

    public void setPostedBy(Integer postedBy) {
        this.postedBy = postedBy;
    }

    public String getPostedByName() {
        return postedByName;
    }

    public void setPostedByName(String postedByName) {
        this.postedByName = postedByName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
