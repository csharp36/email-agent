package com.emailagent.agent.tools;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;
import com.emailagent.email.EmailService;
import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailCategory;
import com.emailagent.email.model.EmailPriority;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class GetDigestTool implements AgentTool {
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public GetDigestTool(EmailService emailService) {
        this.emailService = emailService;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getName() {
        return "get_digest";
    }

    @Override
    public String getDescription() {
        return "Generate a summary digest of recent emails, grouped by category and priority";
    }

    @Override
    public Tool getToolDefinition() {
        ObjectNode properties = objectMapper.createObjectNode();

        ObjectNode limit = properties.putObject("limit");
        limit.put("type", "integer");
        limit.put("description", "Number of recent emails to include in the digest (default 20)");

        return Tool.builder()
                .name(getName())
                .description(getDescription())
                .inputSchema(Tool.InputSchema.builder()
                        .type(JsonValue.from("object"))
                        .properties(JsonValue.from(objectMapper.convertValue(properties, Object.class)))
                        .build())
                .build();
    }

    @Override
    public String execute(JsonValue arguments) {
        JsonNode args = objectMapper.valueToTree(arguments.convert(Object.class));

        int limit = 20;
        if (args.has("limit") && !args.get("limit").isNull()) {
            limit = args.get("limit").asInt();
        }

        List<Email> emails = emailService.getRecentEmails(limit);
        int unreadCount = emailService.getUnreadCount();

        if (emails.isEmpty()) {
            return "No emails found.";
        }

        // Count by category
        Map<EmailCategory, Integer> categoryCount = new EnumMap<>(EmailCategory.class);
        Map<EmailPriority, Integer> priorityCount = new EnumMap<>(EmailPriority.class);
        int uncategorizedCount = 0;

        for (Email email : emails) {
            if (email.getCategory() != null) {
                categoryCount.merge(email.getCategory(), 1, Integer::sum);
            } else {
                uncategorizedCount++;
            }
            priorityCount.merge(email.getPriority(), 1, Integer::sum);
        }

        StringBuilder result = new StringBuilder();
        result.append("=".repeat(50)).append("\n");
        result.append("           EMAIL DIGEST SUMMARY\n");
        result.append("=".repeat(50)).append("\n\n");

        result.append(String.format("Total emails: %d | Unread: %d\n\n", emails.size(), unreadCount));

        // Priority breakdown
        result.append("PRIORITY BREAKDOWN:\n");
        result.append("-".repeat(30)).append("\n");
        int urgentCount = priorityCount.getOrDefault(EmailPriority.URGENT, 0);
        int highCount = priorityCount.getOrDefault(EmailPriority.HIGH, 0);
        int normalCount = priorityCount.getOrDefault(EmailPriority.NORMAL, 0);
        int lowCount = priorityCount.getOrDefault(EmailPriority.LOW, 0);

        if (urgentCount > 0) result.append(String.format("  URGENT: %d\n", urgentCount));
        if (highCount > 0) result.append(String.format("  HIGH: %d\n", highCount));
        result.append(String.format("  NORMAL: %d\n", normalCount));
        if (lowCount > 0) result.append(String.format("  LOW: %d\n", lowCount));
        result.append("\n");

        // Category breakdown
        result.append("CATEGORY BREAKDOWN:\n");
        result.append("-".repeat(30)).append("\n");
        for (Map.Entry<EmailCategory, Integer> entry : categoryCount.entrySet()) {
            result.append(String.format("  %s: %d\n", entry.getKey(), entry.getValue()));
        }
        if (uncategorizedCount > 0) {
            result.append(String.format("  Uncategorized: %d\n", uncategorizedCount));
        }
        result.append("\n");

        // Urgent/High priority emails
        List<Email> importantEmails = emails.stream()
                .filter(e -> e.getPriority() == EmailPriority.URGENT || e.getPriority() == EmailPriority.HIGH)
                .toList();

        if (!importantEmails.isEmpty()) {
            result.append("REQUIRES ATTENTION:\n");
            result.append("-".repeat(30)).append("\n");
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd");
            for (Email email : importantEmails) {
                result.append(String.format("  [%s] %s - %s\n",
                        email.getPriority(),
                        email.getReceivedAt().format(formatter),
                        email.getSubject()));
                result.append(String.format("    From: %s\n",
                        email.getSenderName() != null ? email.getSenderName() : email.getSenderEmail()));
            }
            result.append("\n");
        }

        // Recent unread
        List<Email> recentUnread = emails.stream()
                .filter(e -> !e.isRead())
                .limit(5)
                .toList();

        if (!recentUnread.isEmpty()) {
            result.append("RECENT UNREAD:\n");
            result.append("-".repeat(30)).append("\n");
            for (Email email : recentUnread) {
                result.append(String.format("  [%s] %s\n", email.getId(), email.getSubject()));
            }
        }

        result.append("\n").append("=".repeat(50));

        return result.toString();
    }
}
