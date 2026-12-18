package com.author.crm.bdd.component;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class ComponentScenarioContext {
    private static final String MISSING_USER_MESSAGE = "No registered user for alias: %s";

    private final Map<String, UserSession> users = new ConcurrentHashMap<>();
    private final List<ProducerRecord<String, String>> publishedRecords = new CopyOnWriteArrayList<>();
    private volatile MvcResult lastResult;
    private volatile Long lastTrainingId;

    public void reset() {
        users.clear();
        publishedRecords.clear();
        lastResult = null;
        lastTrainingId = null;
    }

    public void saveUser(String alias, String username, String password, String token) {
        users.put(alias, new UserSession(username, password, token));
    }

    public UserSession user(String alias) {
        UserSession session = users.get(alias);
        if (session == null) {
            throw new IllegalStateException(String.format(MISSING_USER_MESSAGE, alias));
        }
        return session;
    }

    public void updateToken(String alias, String newToken) {
        UserSession existing = user(alias);
        users.put(alias, new UserSession(existing.username(), existing.password(), newToken));
    }

    public MvcResult lastResult() {
        return lastResult;
    }

    public void setLastResult(MvcResult lastResult) {
        this.lastResult = lastResult;
    }

    public Long lastTrainingId() {
        return lastTrainingId;
    }

    public void setLastTrainingId(Long lastTrainingId) {
        this.lastTrainingId = lastTrainingId;
    }

    public List<ProducerRecord<String, String>> publishedRecords() {
        return publishedRecords;
    }

    public void clearPublishedRecords() {
        publishedRecords.clear();
    }

    public record UserSession(String username, String password, String token) {
    }
}
