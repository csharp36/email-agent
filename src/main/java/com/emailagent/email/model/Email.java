package com.emailagent.email.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.Objects;

public class Email {
    private String id;
    private String subject;

    @JsonProperty("senderEmail")
    private String senderEmail;

    @JsonProperty("senderName")
    private String senderName;

    @JsonProperty("bodyText")
    private String bodyText;

    @JsonProperty("receivedAt")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime receivedAt;

    @JsonProperty("isRead")
    private boolean isRead;

    private EmailCategory category;
    private EmailPriority priority;

    public Email() {
        this.priority = EmailPriority.NORMAL;
        this.isRead = false;
    }

    public Email(String id, String subject, String senderEmail, String senderName,
                 String bodyText, LocalDateTime receivedAt) {
        this.id = id;
        this.subject = subject;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
        this.bodyText = bodyText;
        this.receivedAt = receivedAt;
        this.isRead = false;
        this.priority = EmailPriority.NORMAL;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getSenderEmail() {
        return senderEmail;
    }

    public void setSenderEmail(String senderEmail) {
        this.senderEmail = senderEmail;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getBodyText() {
        return bodyText;
    }

    public void setBodyText(String bodyText) {
        this.bodyText = bodyText;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public EmailCategory getCategory() {
        return category;
    }

    public void setCategory(EmailCategory category) {
        this.category = category;
    }

    public EmailPriority getPriority() {
        return priority;
    }

    public void setPriority(EmailPriority priority) {
        this.priority = priority;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Email email = (Email) o;
        return Objects.equals(id, email.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("Email{id='%s', subject='%s', from='%s', priority=%s, category=%s, read=%s}",
                id, subject, senderEmail, priority, category, isRead);
    }
}
