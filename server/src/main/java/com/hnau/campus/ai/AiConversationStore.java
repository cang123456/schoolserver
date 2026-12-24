package com.hnau.campus.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存多轮会话存储
 * <p>仅保留最近 30 分钟活跃会话，单用户最多 20 个会话；不落库，重启即失效（方案 9.1 的保守实现）。</p>
 */
@Component
public class AiConversationStore {

    private static final long TTL_MS = 30 * 60 * 1000L;

    private static final int MAX_CONVERSATIONS_PER_USER = 20;

    private static final int MAX_PENDING_ROUNDS = 10;

    private final Map<String, Conversation> conversations = new ConcurrentHashMap<>();

    private static final class Conversation {
        private final String id;
        private final Long userId;
        private final Deque<ChatMessage> messages = new ArrayDeque<>();
        private volatile long lastActive = System.currentTimeMillis();

        private Conversation(String id, Long userId) {
            this.id = id;
            this.userId = userId;
        }
    }

    /** 新建会话，返回会话 ID */
    public String create(Long userId) {
        purgeExpired();
        cleanUserConversations(userId);
        String id = "c-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        conversations.put(key(userId, id), new Conversation(id, userId));
        return id;
    }

    /** 读取最近 N 轮历史（不含本条提问） */
    public List<ChatMessage> history(Long userId, String conversationId, int rounds) {
        if (userId == null || conversationId == null || conversationId.isBlank()) {
            return List.of();
        }
        Conversation conversation = conversations.get(key(userId, conversationId));
        if (conversation == null) {
            return List.of();
        }
        conversation.lastActive = System.currentTimeMillis();
        int limit = Math.max(rounds, 1) * 2;
        List<ChatMessage> all = new ArrayList<>(conversation.messages);
        return all.size() > limit ? all.subList(all.size() - limit, all.size()) : all;
    }

    /** 追加一条消息（user / assistant），只保留最近若干轮 */
    public void append(Long userId, String conversationId, ChatMessage message) {
        if (userId == null || conversationId == null || conversationId.isBlank()) {
            return;
        }
        Conversation conversation = conversations.computeIfAbsent(
                key(userId, conversationId), k -> new Conversation(conversationId, userId));
        synchronized (conversation.messages) {
            conversation.messages.addLast(message);
            while (conversation.messages.size() > MAX_PENDING_ROUNDS * 2) {
                conversation.messages.removeFirst();
            }
        }
        conversation.lastActive = System.currentTimeMillis();
    }

    /** 最近一次用户提问，用于承接「那软件2301班呢？」这类追问 */
    public String lastUserQuestion(Long userId, String conversationId) {
        if (userId == null || conversationId == null || conversationId.isBlank()) {
            return null;
        }
        Conversation conversation = conversations.get(key(userId, conversationId));
        if (conversation == null) {
            return null;
        }
        synchronized (conversation.messages) {
            java.util.Iterator<ChatMessage> iterator = conversation.messages.descendingIterator();
            while (iterator.hasNext()) {
                ChatMessage message = iterator.next();
                if ("user".equals(message.role())) {
                    return message.content();
                }
            }
        }
        return null;
    }

    /** 清理过期会话 */
    public void purgeExpired() {
        long now = System.currentTimeMillis();
        conversations.entrySet().removeIf(entry -> now - entry.getValue().lastActive > TTL_MS);
    }

    /** 单用户会话数超限时丢弃最久未活跃的会话 */
    private void cleanUserConversations(Long userId) {
        List<Conversation> owned = conversations.values().stream()
                .filter(item -> item.userId.equals(userId))
                .sorted((a, b) -> Long.compare(a.lastActive, b.lastActive))
                .toList();
        int overflow = owned.size() - MAX_CONVERSATIONS_PER_USER + 1;
        for (int i = 0; i < overflow; i++) {
            conversations.remove(key(userId, owned.get(i).id));
        }
    }

    private String key(Long userId, String conversationId) {
        return userId + ":" + conversationId;
    }
}