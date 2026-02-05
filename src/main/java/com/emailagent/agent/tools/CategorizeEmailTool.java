package com.emailagent.agent.tools;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;
import com.emailagent.email.EmailService;
import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailCategory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Optional;

public class CategorizeEmailTool implements AgentTool {
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public CategorizeEmailTool(EmailService emailService) {
        this.emailService = emailService;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getName() {
        return "categorize_email";
    }

    @Override
    public String getDescription() {
        return "Assign a category to an email (INBOX, WORK, PERSONAL, NEWSLETTER, PROMOTIONAL, SOCIAL, UPDATES, SPAM)";
    }

    @Override
    public Tool getToolDefinition() {
        ObjectNode properties = objectMapper.createObjectNode();

        ObjectNode emailId = properties.putObject("email_id");
        emailId.put("type", "string");
        emailId.put("description", "The unique identifier of the email to categorize");

        ObjectNode category = properties.putObject("category");
        category.put("type", "string");
        category.put("description", "The category to assign to the email");
        category.putArray("enum")
                .add("INBOX").add("WORK").add("PERSONAL")
                .add("NEWSLETTER").add("PROMOTIONAL").add("SOCIAL")
                .add("UPDATES").add("SPAM");

        return Tool.builder()
                .name(getName())
                .description(getDescription())
                .inputSchema(Tool.InputSchema.builder()
                        .type(JsonValue.from("object"))
                        .properties(JsonValue.from(objectMapper.convertValue(properties, Object.class)))
                        .putAdditionalProperty("required", JsonValue.from(java.util.List.of("email_id", "category")))
                        .build())
                .build();
    }

    @Override
    public String execute(JsonValue arguments) {
        JsonNode args = objectMapper.valueToTree(arguments.convert(Object.class));
        String emailId = args.get("email_id").asText();
        String categoryStr = args.get("category").asText();

        Optional<Email> emailOpt = emailService.getEmail(emailId);
        if (emailOpt.isEmpty()) {
            return String.format("Error: Email with ID '%s' not found.", emailId);
        }

        EmailCategory category;
        try {
            category = EmailCategory.valueOf(categoryStr);
        } catch (IllegalArgumentException e) {
            return String.format("Error: Invalid category '%s'. Valid categories are: INBOX, WORK, PERSONAL, NEWSLETTER, PROMOTIONAL, SOCIAL, UPDATES, SPAM", categoryStr);
        }

        emailService.categorizeEmail(emailId, category);

        Email email = emailOpt.get();
        return String.format("Successfully categorized email '%s' as %s.", email.getSubject(), category);
    }
}
