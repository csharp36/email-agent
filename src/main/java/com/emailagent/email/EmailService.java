package com.emailagent.email;

import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailCategory;
import com.emailagent.email.model.EmailPriority;

import java.util.List;
import java.util.Optional;

public interface EmailService {
    List<Email> listEmails(EmailCategory category, EmailPriority priority, Boolean unreadOnly);
    Optional<Email> getEmail(String id);
    List<Email> searchEmails(String query);
    void categorizeEmail(String id, EmailCategory category);
    void setPriority(String id, EmailPriority priority);
    void markAsRead(String id);
    List<Email> getRecentEmails(int limit);
    int getUnreadCount();
}
