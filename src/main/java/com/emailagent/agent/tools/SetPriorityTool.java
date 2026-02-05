package com.emailagent.agent.tools;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;
import com.emailagent.email.EmailService;
import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailPriority;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Optional;

public class SetPriorityTool implements AgentTool {
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public SetPriorityTool(EmailService emailService) {
        this.emailService = emailService;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getName() {
        return "set_priority";
    }

    @Override
    public String getDescription() {
        return "Set the priority level of an email (LOW, NORMAL, HIGH, URGENT)";
    }

    @Override
    public Tool getToolDefinition() {
        ObjectNode properties = objectMapper.createObjectNode();

        ObjectNode emailId = properties.putObject("email_id");
        emailId.put("type", "string");
        emailId.put("description", "The unique identifier of the email");

        ObjectNode priority = properties.putObject("priority");
        priority.put("type", "string");
        priority.put("description", "The priority level to set");
        priority.putArray("enum").add("LOW").add("NORMAL").add("HIGH").add("URGENT");

        return Tool.builder()
                .name(getName())
                .description(getDescription())
                .inputSchema(Tool.InputSchema.builder()
                        .type(JsonValue.from("object"))
                        .properties(JsonValue.from(objectMapper.convertValue(properties, Object.class)))
                        .putAdditionalProperty("required", JsonValue.from(java.util.List.of("email_id", "priority")))
                        .build())
                .build();
    }

    @Override
    public String execute(JsonValue arguments) {
        JsonNode args = objectMapper.valueToTree(arguments.convert(Object.class));
        String emailId = args.get("email_id").asText();
        String priorityStr = args.get("priority").asText();

        Optional<Email> emailOpt = emailService.getEmail(emailId);
        if (emailOpt.isEmpty()) {
            return String.format("Error: Email with ID '%s' not found.", emailId);
        }

        EmailPriority priority;
        try {
            priority = EmailPriority.valueOf(priorityStr);
        } catch (IllegalArgumentException e) {
            return String.format("Error: Invalid priority '%s'. Valid priorities are: LOW, NORMAL, HIGH, URGENT", priorityStr);
        }

        emailService.setPriority(emailId, priority);

        Email email = emailOpt.get();
        return String.format("Successfully set priority of email '%s' to %s.", email.getSubject(), priority);
    }
}
