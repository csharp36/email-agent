package com.emailagent.agent.tools;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;
import com.emailagent.email.EmailService;
import com.emailagent.email.model.Email;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class SearchEmailsTool implements AgentTool {
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public SearchEmailsTool(EmailService emailService) {
        this.emailService = emailService;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getName() {
        return "search_emails";
    }

    @Override
    public String getDescription() {
        return "Search emails by keywords in subject, body, sender email, or sender name";
    }

    @Override
    public Tool getToolDefinition() {
        ObjectNode properties = objectMapper.createObjectNode();

        ObjectNode query = properties.putObject("query");
        query.put("type", "string");
        query.put("description", "The search query to find in email subject, body, or sender");

        return Tool.builder()
                .name(getName())
                .description(getDescription())
                .inputSchema(Tool.InputSchema.builder()
                        .type(JsonValue.from("object"))
                        .properties(JsonValue.from(objectMapper.convertValue(properties, Object.class)))
                        .putAdditionalProperty("required", JsonValue.from(java.util.List.of("query")))
                        .build())
                .build();
    }

    @Override
    public String execute(JsonValue arguments) {
        JsonNode args = objectMapper.valueToTree(arguments.convert(Object.class));
        String query = args.get("query").asText();
        List<Email> emails = emailService.searchEmails(query);

        if (emails.isEmpty()) {
            return String.format("No emails found matching '%s'.", query);
        }

        StringBuilder result = new StringBuilder();
        result.append(String.format("Found %d emails matching '%s':\n\n", emails.size(), query));

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm");
        for (Email email : emails) {
            result.append(String.format("- [%s] %s\n", email.getId(), email.getSubject()));
            result.append(String.format("  From: %s <%s>\n",
                    email.getSenderName() != null ? email.getSenderName() : "Unknown",
                    email.getSenderEmail()));
            result.append(String.format("  Date: %s | Priority: %s | %s\n\n",
                    email.getReceivedAt().format(formatter),
                    email.getPriority(),
                    email.isRead() ? "Read" : "Unread"));
        }

        return result.toString();
    }
}
