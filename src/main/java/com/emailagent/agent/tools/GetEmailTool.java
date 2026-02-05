package com.emailagent.agent.tools;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;
import com.emailagent.email.EmailService;
import com.emailagent.email.model.Email;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class GetEmailTool implements AgentTool {
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public GetEmailTool(EmailService emailService) {
        this.emailService = emailService;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getName() {
        return "get_email";
    }

    @Override
    public String getDescription() {
        return "Get the full content of a specific email by its ID";
    }

    @Override
    public Tool getToolDefinition() {
        ObjectNode properties = objectMapper.createObjectNode();

        ObjectNode emailId = properties.putObject("email_id");
        emailId.put("type", "string");
        emailId.put("description", "The unique identifier of the email to retrieve");

        return Tool.builder()
                .name(getName())
                .description(getDescription())
                .inputSchema(Tool.InputSchema.builder()
                        .type(JsonValue.from("object"))
                        .properties(JsonValue.from(objectMapper.convertValue(properties, Object.class)))
                        .putAdditionalProperty("required", JsonValue.from(java.util.List.of("email_id")))
                        .build())
                .build();
    }

    @Override
    public String execute(JsonValue arguments) {
        JsonNode args = objectMapper.valueToTree(arguments.convert(Object.class));
        String emailId = args.get("email_id").asText();
        Optional<Email> emailOpt = emailService.getEmail(emailId);

        if (emailOpt.isEmpty()) {
            return String.format("Error: Email with ID '%s' not found.", emailId);
        }

        Email email = emailOpt.get();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' HH:mm");

        StringBuilder result = new StringBuilder();
        result.append("=".repeat(60)).append("\n");
        result.append(String.format("Subject: %s\n", email.getSubject()));
        result.append(String.format("From: %s <%s>\n",
                email.getSenderName() != null ? email.getSenderName() : "Unknown",
                email.getSenderEmail()));
        result.append(String.format("Date: %s\n", email.getReceivedAt().format(formatter)));
        result.append(String.format("ID: %s\n", email.getId()));
        result.append(String.format("Priority: %s | Category: %s\n",
                email.getPriority(),
                email.getCategory() != null ? email.getCategory() : "Uncategorized"));
        result.append("=".repeat(60)).append("\n\n");
        result.append(email.getBodyText());
        result.append("\n\n").append("=".repeat(60));

        return result.toString();
    }
}
