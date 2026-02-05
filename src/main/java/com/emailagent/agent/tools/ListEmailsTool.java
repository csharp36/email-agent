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
import java.util.List;

public class ListEmailsTool implements AgentTool {
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public ListEmailsTool(EmailService emailService) {
        this.emailService = emailService;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getName() {
        return "list_emails";
    }

    @Override
    public String getDescription() {
        return "List emails with optional filters for category, priority, and unread status";
    }

    @Override
    public Tool getToolDefinition() {
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");

        ObjectNode properties = schema.putObject("properties");

        ObjectNode category = properties.putObject("category");
        category.put("type", "string");
        category.put("description", "Filter by category");
        category.putArray("enum")
                .add("INBOX").add("WORK").add("PERSONAL")
                .add("NEWSLETTER").add("PROMOTIONAL").add("SOCIAL")
                .add("UPDATES").add("SPAM");

        ObjectNode priority = properties.putObject("priority");
        priority.put("type", "string");
        priority.put("description", "Filter by priority");
        priority.putArray("enum")
                .add("LOW").add("NORMAL").add("HIGH").add("URGENT");

        ObjectNode unreadOnly = properties.putObject("unread_only");
        unreadOnly.put("type", "boolean");
        unreadOnly.put("description", "If true, only return unread emails");

        ObjectNode limit = properties.putObject("limit");
        limit.put("type", "integer");
        limit.put("description", "Maximum number of emails to return (default 20)");

        schema.putArray("required");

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

        EmailCategory category = null;
        EmailPriority priority = null;
        Boolean unreadOnly = null;
        int limit = 20;

        if (args.has("category") && !args.get("category").isNull()) {
            category = EmailCategory.valueOf(args.get("category").asText());
        }
        if (args.has("priority") && !args.get("priority").isNull()) {
            priority = EmailPriority.valueOf(args.get("priority").asText());
        }
        if (args.has("unread_only") && !args.get("unread_only").isNull()) {
            unreadOnly = args.get("unread_only").asBoolean();
        }
        if (args.has("limit") && !args.get("limit").isNull()) {
            limit = args.get("limit").asInt();
        }

        List<Email> emails = emailService.listEmails(category, priority, unreadOnly);
        if (emails.size() > limit) {
            emails = emails.subList(0, limit);
        }

        StringBuilder result = new StringBuilder();
        result.append(String.format("Found %d emails", emails.size()));
        if (category != null) result.append(String.format(" in category %s", category));
        if (priority != null) result.append(String.format(" with priority %s", priority));
        if (Boolean.TRUE.equals(unreadOnly)) result.append(" (unread only)");
        result.append(":\n\n");

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm");
        for (Email email : emails) {
            result.append(String.format("- [%s] %s\n", email.getId(), email.getSubject()));
            result.append(String.format("  From: %s <%s>\n",
                    email.getSenderName() != null ? email.getSenderName() : "Unknown",
                    email.getSenderEmail()));
            result.append(String.format("  Date: %s | Priority: %s | Category: %s | %s\n\n",
                    email.getReceivedAt().format(formatter),
                    email.getPriority(),
                    email.getCategory() != null ? email.getCategory() : "Uncategorized",
                    email.isRead() ? "Read" : "Unread"));
        }

        return result.toString();
    }
}
