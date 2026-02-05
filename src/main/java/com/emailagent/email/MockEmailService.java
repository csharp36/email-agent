package com.emailagent.email;

import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailCategory;
import com.emailagent.email.model.EmailPriority;
import com.emailagent.persistence.EmailRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

public class MockEmailService implements EmailService {
    private final EmailRepository repository;
    private final ObjectMapper objectMapper;

    public MockEmailService() {
        this.repository = new EmailRepository();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        loadMockData();
    }

    private void loadMockData() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("mock_emails.json")) {
            if (is == null) {
                System.err.println("Warning: mock_emails.json not found, starting with empty database");
                return;
            }
            List<Email> emails = objectMapper.readValue(is, new TypeReference<List<Email>>() {});
            repository.saveAll(emails);
            System.out.println("Loaded " + emails.size() + " mock emails");
        } catch (IOException e) {
            System.err.println("Failed to load mock emails: " + e.getMessage());
        }
    }

    @Override
    public List<Email> listEmails(EmailCategory category, EmailPriority priority, Boolean unreadOnly) {
        return repository.findWithFilters(category, priority, unreadOnly);
    }

    @Override
    public Optional<Email> getEmail(String id) {
        Optional<Email> email = repository.findById(id);
        email.ifPresent(e -> repository.markAsRead(e.getId()));
        return email;
    }

    @Override
    public List<Email> searchEmails(String query) {
        return repository.search(query);
    }

    @Override
    public void categorizeEmail(String id, EmailCategory category) {
        repository.updateCategory(id, category);
    }

    @Override
    public void setPriority(String id, EmailPriority priority) {
        repository.updatePriority(id, priority);
    }

    @Override
    public void markAsRead(String id) {
        repository.markAsRead(id);
    }

    @Override
    public List<Email> getRecentEmails(int limit) {
        return repository.findRecent(limit);
    }

    @Override
    public int getUnreadCount() {
        return repository.countUnread();
    }
}
