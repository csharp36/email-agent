package com.emailagent;

import com.emailagent.cli.EmailAgentRepl;
import com.emailagent.persistence.DatabaseManager;

public class Main {
    public static void main(String[] args) {
        boolean debugMode = false;

        for (String arg : args) {
            if (arg.equals("--debug") || arg.equals("-d")) {
                debugMode = true;
            }
        }

        // Initialize database
        DatabaseManager.getInstance();

        // Run REPL
        EmailAgentRepl repl = new EmailAgentRepl(debugMode);

        // Register shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DatabaseManager.getInstance().close();
        }));

        repl.run();
    }
}
