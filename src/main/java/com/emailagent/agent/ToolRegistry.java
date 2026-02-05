package com.emailagent.agent;

import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolUnion;
import com.emailagent.agent.tools.*;
import com.emailagent.email.EmailService;

import java.util.*;

public class ToolRegistry {
    private final Map<String, AgentTool> tools;

    public ToolRegistry(EmailService emailService) {
        this.tools = new LinkedHashMap<>();
        registerDefaultTools(emailService);
    }

    private void registerDefaultTools(EmailService emailService) {
        register(new ListEmailsTool(emailService));
        register(new GetEmailTool(emailService));
        register(new SearchEmailsTool(emailService));
        register(new CategorizeEmailTool(emailService));
        register(new SetPriorityTool(emailService));
        register(new GetDigestTool(emailService));
    }

    public void register(AgentTool tool) {
        tools.put(tool.getName(), tool);
    }

    public Optional<AgentTool> getTool(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public List<ToolUnion> getToolDefinitions() {
        return tools.values().stream()
                .map(AgentTool::getToolDefinition)
                .map(ToolUnion::ofTool)
                .toList();
    }

    public Collection<AgentTool> getAllTools() {
        return tools.values();
    }
}
