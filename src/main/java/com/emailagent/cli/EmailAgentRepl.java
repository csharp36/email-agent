package com.emailagent.cli;

import com.emailagent.agent.AgentOrchestrator;
import com.emailagent.email.EmailService;
import com.emailagent.email.MockEmailService;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.reader.EndOfFileException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.IOException;

public class EmailAgentRepl {
    private static final String PROMPT = "> ";
    private static final String WELCOME_MESSAGE = """

        ╔═══════════════════════════════════════════════════════════╗
        ║              Email Organization Assistant                  ║
        ╠═══════════════════════════════════════════════════════════╣
        ║  I can help you organize and manage your emails.          ║
        ║                                                           ║
        ║  Try asking me to:                                        ║
        ║    - Show unread emails                                   ║
        ║    - Search for emails about "budget"                     ║
        ║    - Categorize email-003 as NEWSLETTER                   ║
        ║    - Give me a digest of my inbox                         ║
        ║                                                           ║
        ║  Commands:                                                ║
        ║    quit, exit    - Exit the assistant                     ║
        ║    clear, reset  - Clear conversation history             ║
        ║    help          - Show this message                      ║
        ╚═══════════════════════════════════════════════════════════╝

        """;

    private final AgentOrchestrator orchestrator;
    private final boolean debugMode;

    public EmailAgentRepl(boolean debugMode) {
        this.debugMode = debugMode;
        EmailService emailService = new MockEmailService();
        this.orchestrator = new AgentOrchestrator(emailService, debugMode);
    }

    public void run() {
        try {
            Terminal terminal = TerminalBuilder.builder()
                    .system(true)
                    .build();

            LineReader reader = LineReaderBuilder.builder()
                    .terminal(terminal)
                    .build();

            System.out.println(WELCOME_MESSAGE);

            while (true) {
                String line;
                try {
                    line = reader.readLine(PROMPT);
                } catch (UserInterruptException e) {
                    // Ctrl+C
                    continue;
                } catch (EndOfFileException e) {
                    // Ctrl+D
                    break;
                }

                if (line == null || line.isBlank()) {
                    continue;
                }

                String input = line.trim();
                String lowerInput = input.toLowerCase();

                // Handle commands
                if (lowerInput.equals("quit") || lowerInput.equals("exit")) {
                    System.out.println("\nGoodbye!");
                    break;
                }

                if (lowerInput.equals("clear") || lowerInput.equals("reset")) {
                    orchestrator.resetConversation();
                    System.out.println("\nConversation cleared.\n");
                    continue;
                }

                if (lowerInput.equals("help")) {
                    System.out.println(WELCOME_MESSAGE);
                    continue;
                }

                // Process with agent
                try {
                    System.out.println();
                    String response = orchestrator.processUserInput(input);
                    System.out.println(response);
                    System.out.println();
                } catch (Exception e) {
                    System.err.println("\nError processing request: " + e.getMessage());
                    if (debugMode) {
                        e.printStackTrace();
                    }
                    System.out.println();
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to initialize terminal: " + e.getMessage());
            runFallback();
        }
    }

    private void runFallback() {
        // Fallback to basic console if JLine fails
        System.out.println(WELCOME_MESSAGE);

        java.util.Scanner scanner = new java.util.Scanner(System.in);

        while (true) {
            System.out.print(PROMPT);
            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.isBlank()) {
                continue;
            }

            String lowerInput = input.toLowerCase();

            if (lowerInput.equals("quit") || lowerInput.equals("exit")) {
                System.out.println("\nGoodbye!");
                break;
            }

            if (lowerInput.equals("clear") || lowerInput.equals("reset")) {
                orchestrator.resetConversation();
                System.out.println("\nConversation cleared.\n");
                continue;
            }

            if (lowerInput.equals("help")) {
                System.out.println(WELCOME_MESSAGE);
                continue;
            }

            try {
                System.out.println();
                String response = orchestrator.processUserInput(input);
                System.out.println(response);
                System.out.println();
            } catch (Exception e) {
                System.err.println("\nError: " + e.getMessage());
                if (debugMode) {
                    e.printStackTrace();
                }
                System.out.println();
            }
        }

        scanner.close();
    }
}
