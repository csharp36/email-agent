package com.emailagent.email;

import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailCategory;
import com.emailagent.email.model.EmailPriority;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

public class GmailEmailService implements EmailService {
    private static final String APPLICATION_NAME = "Email Organization Agent";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String TOKENS_DIRECTORY_PATH = "tokens";
    private static final List<String> SCOPES = Arrays.asList(
            GmailScopes.GMAIL_READONLY,
            GmailScopes.GMAIL_MODIFY,
            GmailScopes.GMAIL_LABELS
    );
    private static final String CREDENTIALS_FILE_PATH = "/credentials.json";
    private static final String USER_ID = "me";

    // Custom label prefix for our app
    private static final String LABEL_PREFIX = "EmailAgent/";
    private static final String PRIORITY_LABEL_PREFIX = LABEL_PREFIX + "Priority/";
    private static final String CATEGORY_LABEL_PREFIX = LABEL_PREFIX + "Category/";

    private final Gmail gmail;
    private final Map<String, String> labelIdCache = new HashMap<>();

    public GmailEmailService() {
        try {
            NetHttpTransport httpTransport = GoogleNetHttpTransport.newTrustedTransport();
            Credential credential = getCredentials(httpTransport);
            this.gmail = new Gmail.Builder(httpTransport, JSON_FACTORY, credential)
                    .setApplicationName(APPLICATION_NAME)
                    .build();
            ensureCustomLabelsExist();
            System.out.println("Connected to Gmail successfully!");
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize Gmail service", e);
        }
    }

    private Credential getCredentials(NetHttpTransport httpTransport) throws IOException {
        InputStream in = GmailEmailService.class.getResourceAsStream(CREDENTIALS_FILE_PATH);
        if (in == null) {
            throw new FileNotFoundException("credentials.json not found in resources. " +
                    "Please download it from Google Cloud Console and place it in src/main/resources/");
        }

        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                httpTransport, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(new File(TOKENS_DIRECTORY_PATH)))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();
        return new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
    }

    private void ensureCustomLabelsExist() {
        try {
            // Create priority labels
            for (EmailPriority priority : EmailPriority.values()) {
                getOrCreateLabel(PRIORITY_LABEL_PREFIX + priority.name());
            }
            // Create category labels
            for (EmailCategory category : EmailCategory.values()) {
                getOrCreateLabel(CATEGORY_LABEL_PREFIX + category.name());
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not create custom labels: " + e.getMessage());
        }
    }

    private String getOrCreateLabel(String labelName) throws IOException {
        if (labelIdCache.containsKey(labelName)) {
            return labelIdCache.get(labelName);
        }

        // Check if label exists
        ListLabelsResponse response = gmail.users().labels().list(USER_ID).execute();
        for (Label label : response.getLabels()) {
            if (label.getName().equals(labelName)) {
                labelIdCache.put(labelName, label.getId());
                return label.getId();
            }
        }

        // Create label if it doesn't exist
        Label newLabel = new Label()
                .setName(labelName)
                .setLabelListVisibility("labelShow")
                .setMessageListVisibility("show");
        Label created = gmail.users().labels().create(USER_ID, newLabel).execute();
        labelIdCache.put(labelName, created.getId());
        return created.getId();
    }

    @Override
    public List<Email> listEmails(EmailCategory category, EmailPriority priority, Boolean unreadOnly) {
        try {
            StringBuilder query = new StringBuilder();

            if (Boolean.TRUE.equals(unreadOnly)) {
                query.append("is:unread ");
            }

            if (category != null) {
                query.append("label:").append(CATEGORY_LABEL_PREFIX.replace("/", "-"))
                        .append(category.name()).append(" ");
            }

            if (priority != null) {
                query.append("label:").append(PRIORITY_LABEL_PREFIX.replace("/", "-"))
                        .append(priority.name()).append(" ");
            }

            Gmail.Users.Messages.List request = gmail.users().messages().list(USER_ID)
                    .setMaxResults(50L);

            if (!query.isEmpty()) {
                request.setQ(query.toString().trim());
            }

            ListMessagesResponse response = request.execute();
            List<Message> messages = response.getMessages();

            if (messages == null || messages.isEmpty()) {
                return new ArrayList<>();
            }

            return messages.stream()
                    .map(this::fetchFullMessage)
                    .filter(Objects::nonNull)
                    .map(this::convertToEmail)
                    .collect(Collectors.toList());

        } catch (IOException e) {
            throw new RuntimeException("Failed to list emails", e);
        }
    }

    @Override
    public Optional<Email> getEmail(String id) {
        try {
            Message message = gmail.users().messages().get(USER_ID, id)
                    .setFormat("full")
                    .execute();

            // Mark as read
            ModifyMessageRequest modifyRequest = new ModifyMessageRequest()
                    .setRemoveLabelIds(Collections.singletonList("UNREAD"));
            gmail.users().messages().modify(USER_ID, id, modifyRequest).execute();

            return Optional.of(convertToEmail(message));
        } catch (IOException e) {
            System.err.println("Failed to get email: " + e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public List<Email> searchEmails(String query) {
        try {
            ListMessagesResponse response = gmail.users().messages().list(USER_ID)
                    .setQ(query)
                    .setMaxResults(20L)
                    .execute();

            List<Message> messages = response.getMessages();
            if (messages == null || messages.isEmpty()) {
                return new ArrayList<>();
            }

            return messages.stream()
                    .map(this::fetchFullMessage)
                    .filter(Objects::nonNull)
                    .map(this::convertToEmail)
                    .collect(Collectors.toList());

        } catch (IOException e) {
            throw new RuntimeException("Failed to search emails", e);
        }
    }

    @Override
    public void categorizeEmail(String id, EmailCategory category) {
        try {
            // Remove existing category labels
            Message message = gmail.users().messages().get(USER_ID, id).execute();
            List<String> labelsToRemove = new ArrayList<>();

            for (String labelId : message.getLabelIds()) {
                Label label = gmail.users().labels().get(USER_ID, labelId).execute();
                if (label.getName() != null && label.getName().startsWith(CATEGORY_LABEL_PREFIX)) {
                    labelsToRemove.add(labelId);
                }
            }

            // Add new category label
            String newLabelId = getOrCreateLabel(CATEGORY_LABEL_PREFIX + category.name());

            ModifyMessageRequest modifyRequest = new ModifyMessageRequest()
                    .setAddLabelIds(Collections.singletonList(newLabelId))
                    .setRemoveLabelIds(labelsToRemove);

            gmail.users().messages().modify(USER_ID, id, modifyRequest).execute();

        } catch (IOException e) {
            throw new RuntimeException("Failed to categorize email", e);
        }
    }

    @Override
    public void setPriority(String id, EmailPriority priority) {
        try {
            // Remove existing priority labels
            Message message = gmail.users().messages().get(USER_ID, id).execute();
            List<String> labelsToRemove = new ArrayList<>();

            for (String labelId : message.getLabelIds()) {
                Label label = gmail.users().labels().get(USER_ID, labelId).execute();
                if (label.getName() != null && label.getName().startsWith(PRIORITY_LABEL_PREFIX)) {
                    labelsToRemove.add(labelId);
                }
            }

            // Add new priority label
            String newLabelId = getOrCreateLabel(PRIORITY_LABEL_PREFIX + priority.name());

            ModifyMessageRequest modifyRequest = new ModifyMessageRequest()
                    .setAddLabelIds(Collections.singletonList(newLabelId))
                    .setRemoveLabelIds(labelsToRemove);

            gmail.users().messages().modify(USER_ID, id, modifyRequest).execute();

            // Also star urgent/high priority emails
            if (priority == EmailPriority.URGENT || priority == EmailPriority.HIGH) {
                ModifyMessageRequest starRequest = new ModifyMessageRequest()
                        .setAddLabelIds(Collections.singletonList("STARRED"));
                gmail.users().messages().modify(USER_ID, id, starRequest).execute();
            }

        } catch (IOException e) {
            throw new RuntimeException("Failed to set priority", e);
        }
    }

    @Override
    public void markAsRead(String id) {
        try {
            ModifyMessageRequest modifyRequest = new ModifyMessageRequest()
                    .setRemoveLabelIds(Collections.singletonList("UNREAD"));
            gmail.users().messages().modify(USER_ID, id, modifyRequest).execute();
        } catch (IOException e) {
            throw new RuntimeException("Failed to mark email as read", e);
        }
    }

    @Override
    public List<Email> getRecentEmails(int limit) {
        try {
            ListMessagesResponse response = gmail.users().messages().list(USER_ID)
                    .setMaxResults((long) limit)
                    .execute();

            List<Message> messages = response.getMessages();
            if (messages == null || messages.isEmpty()) {
                return new ArrayList<>();
            }

            return messages.stream()
                    .map(this::fetchFullMessage)
                    .filter(Objects::nonNull)
                    .map(this::convertToEmail)
                    .collect(Collectors.toList());

        } catch (IOException e) {
            throw new RuntimeException("Failed to get recent emails", e);
        }
    }

    @Override
    public int getUnreadCount() {
        try {
            ListMessagesResponse response = gmail.users().messages().list(USER_ID)
                    .setQ("is:unread")
                    .execute();
            return response.getMessages() != null ? response.getMessages().size() : 0;
        } catch (IOException e) {
            throw new RuntimeException("Failed to get unread count", e);
        }
    }

    private Message fetchFullMessage(Message partialMessage) {
        try {
            return gmail.users().messages().get(USER_ID, partialMessage.getId())
                    .setFormat("full")
                    .execute();
        } catch (IOException e) {
            System.err.println("Failed to fetch message " + partialMessage.getId() + ": " + e.getMessage());
            return null;
        }
    }

    private Email convertToEmail(Message message) {
        Email email = new Email();
        email.setId(message.getId());

        // Parse headers
        MessagePartHeader subjectHeader = null;
        MessagePartHeader fromHeader = null;

        if (message.getPayload() != null && message.getPayload().getHeaders() != null) {
            for (MessagePartHeader header : message.getPayload().getHeaders()) {
                if ("Subject".equalsIgnoreCase(header.getName())) {
                    subjectHeader = header;
                } else if ("From".equalsIgnoreCase(header.getName())) {
                    fromHeader = header;
                }
            }
        }

        email.setSubject(subjectHeader != null ? subjectHeader.getValue() : "(No Subject)");

        if (fromHeader != null) {
            String from = fromHeader.getValue();
            // Parse "Name <email@example.com>" format
            if (from.contains("<") && from.contains(">")) {
                int start = from.indexOf("<");
                int end = from.indexOf(">");
                email.setSenderEmail(from.substring(start + 1, end));
                email.setSenderName(from.substring(0, start).trim().replace("\"", ""));
            } else {
                email.setSenderEmail(from);
                email.setSenderName(null);
            }
        }

        // Parse body
        email.setBodyText(extractBody(message));

        // Parse timestamp
        if (message.getInternalDate() != null) {
            email.setReceivedAt(LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(message.getInternalDate()),
                    ZoneId.systemDefault()));
        } else {
            email.setReceivedAt(LocalDateTime.now());
        }

        // Check if unread
        List<String> labelIds = message.getLabelIds();
        email.setRead(labelIds == null || !labelIds.contains("UNREAD"));

        // Parse category and priority from custom labels
        email.setCategory(extractCategory(labelIds));
        email.setPriority(extractPriority(labelIds));

        return email;
    }

    private String extractBody(Message message) {
        if (message.getPayload() == null) {
            return "";
        }

        // Try to get plain text body
        String body = extractBodyFromPart(message.getPayload());
        if (body != null && !body.isEmpty()) {
            return body;
        }

        // Fallback to snippet
        return message.getSnippet() != null ? message.getSnippet() : "";
    }

    private String extractBodyFromPart(MessagePart part) {
        if (part.getBody() != null && part.getBody().getData() != null) {
            byte[] bodyBytes = Base64.getUrlDecoder().decode(part.getBody().getData());
            return new String(bodyBytes, StandardCharsets.UTF_8);
        }

        if (part.getParts() != null) {
            for (MessagePart subPart : part.getParts()) {
                // Prefer plain text
                if ("text/plain".equals(subPart.getMimeType())) {
                    String body = extractBodyFromPart(subPart);
                    if (body != null && !body.isEmpty()) {
                        return body;
                    }
                }
            }
            // Fallback to any text content
            for (MessagePart subPart : part.getParts()) {
                String body = extractBodyFromPart(subPart);
                if (body != null && !body.isEmpty()) {
                    return body;
                }
            }
        }

        return null;
    }

    private EmailCategory extractCategory(List<String> labelIds) {
        if (labelIds == null) return null;

        try {
            for (String labelId : labelIds) {
                Label label = gmail.users().labels().get(USER_ID, labelId).execute();
                if (label.getName() != null && label.getName().startsWith(CATEGORY_LABEL_PREFIX)) {
                    String categoryName = label.getName().substring(CATEGORY_LABEL_PREFIX.length());
                    return EmailCategory.valueOf(categoryName);
                }
            }
        } catch (Exception e) {
            // Ignore errors in category extraction
        }

        // Map Gmail categories to our categories
        if (labelIds.contains("CATEGORY_PROMOTIONS")) return EmailCategory.PROMOTIONAL;
        if (labelIds.contains("CATEGORY_SOCIAL")) return EmailCategory.SOCIAL;
        if (labelIds.contains("CATEGORY_UPDATES")) return EmailCategory.UPDATES;

        return null;
    }

    private EmailPriority extractPriority(List<String> labelIds) {
        if (labelIds == null) return EmailPriority.NORMAL;

        try {
            for (String labelId : labelIds) {
                Label label = gmail.users().labels().get(USER_ID, labelId).execute();
                if (label.getName() != null && label.getName().startsWith(PRIORITY_LABEL_PREFIX)) {
                    String priorityName = label.getName().substring(PRIORITY_LABEL_PREFIX.length());
                    return EmailPriority.valueOf(priorityName);
                }
            }
        } catch (Exception e) {
            // Ignore errors in priority extraction
        }

        // Starred emails are high priority
        if (labelIds.contains("STARRED")) return EmailPriority.HIGH;

        return EmailPriority.NORMAL;
    }
}
