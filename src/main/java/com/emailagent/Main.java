package com.emailagent;

import com.emailagent.cli.EmailAgentRepl;
import com.emailagent.persistence.DatabaseManager;

public class Main {
    public static void main(String[] args) {
        boolean debugMode = false;
        boolean useGmail = false;

        for (String arg : args) {
            if (arg.equals("--debug") || arg.equals("-d")) {
                debugMode = true;
            }
            if (arg.equals("--gmail") || arg.equals("-g")) {
                useGmail = true;
            }
        }

        // Initialize database (used for local storage even with Gmail)
        DatabaseManager.getInstance();

        // Run REPL
        EmailAgentRepl repl = new EmailAgentRepl(debugMode, useGmail);

        // Register shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DatabaseManager.getInstance().close();
        }));

        repl.run();
    }
}
