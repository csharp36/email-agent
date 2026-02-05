package com.emailagent.agent;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.*;
import com.emailagent.email.EmailService;

import java.util.ArrayList;
import java.util.List;

public class AgentOrchestrator {
    private static final String MODEL = "claude-sonnet-4-20250514";
    private static final int MAX_TOKENS = 4096;
    private static final int MAX_TOOL_ITERATIONS = 10;

    private final AnthropicClient client;
    private final ToolRegistry toolRegistry;
    private final ToolExecutor toolExecutor;
    private final ConversationManager conversationManager;
    private final boolean debugMode;

    public AgentOrchestrator(EmailService emailService, boolean debugMode) {
        this.client = AnthropicOkHttpClient.fromEnv();
        this.toolRegistry = new ToolRegistry(emailService);
        this.toolExecutor = new ToolExecutor(toolRegistry, debugMode);
        this.conversationManager = new ConversationManager();
        this.debugMode = debugMode;
    }

    public String processUserInput(String userInput) {
        conversationManager.addUserMessage(userInput);

        int iterations = 0;
        String finalResponse = "";

        while (iterations < MAX_TOOL_ITERATIONS) {
            iterations++;

            if (debugMode) {
                System.out.println("\n[DEBUG] Iteration " + iterations);
            }

            Message response = callClaude();

            if (debugMode) {
                System.out.println("[DEBUG] Stop reason: " + response.stopReason());
            }

            conversationManager.addAssistantMessage(response);

            // Check if there are tool calls
            List<ToolUseBlock> toolCalls = extractToolCalls(response);

            if (toolCalls.isEmpty()) {
                // No tool calls, extract text response
                finalResponse = extractTextResponse(response);
                break;
            }

            // Execute each tool call
            for (ToolUseBlock toolCall : toolCalls) {
                String result = toolExecutor.execute(toolCall.name(), toolCall._input());
                conversationManager.addToolResult(toolCall.id(), result);
            }

            // Check stop reason
            if (response.stopReason().isPresent() && response.stopReason().get() == StopReason.END_TURN) {
                finalResponse = extractTextResponse(response);
                if (!finalResponse.isEmpty()) {
                    break;
                }
            }
        }

        if (iterations >= MAX_TOOL_ITERATIONS) {
            return "I apologize, but I reached the maximum number of tool iterations. Please try a simpler request.";
        }

        return finalResponse;
    }

    private Message callClaude() {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(MAX_TOKENS)
                .system(conversationManager.getSystemPrompt())
                .messages(conversationManager.getMessages())
                .tools(toolRegistry.getToolDefinitions())
                .build();

        return client.messages().create(params);
    }

    private List<ToolUseBlock> extractToolCalls(Message response) {
        List<ToolUseBlock> toolCalls = new ArrayList<>();
        for (ContentBlock block : response.content()) {
            if (block.isToolUse()) {
                toolCalls.add(block.asToolUse());
            }
        }
        return toolCalls;
    }

    private String extractTextResponse(Message response) {
        StringBuilder text = new StringBuilder();
        for (ContentBlock block : response.content()) {
            if (block.isText()) {
                if (!text.isEmpty()) {
                    text.append("\n");
                }
                text.append(block.asText().text());
            }
        }
        return text.toString();
    }

    public void resetConversation() {
        conversationManager.clear();
    }
}
