package at.aau.ase.messaging;

import at.aau.ase.messaging.dto.MessageResponse;
import at.aau.ase.notification.NotificationService;
import at.aau.ase.notification.NotificationType;
import at.aau.ase.realtime.RealtimeEvent;
import at.aau.ase.realtime.WebSocketConfig;
import at.aau.ase.user.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Business rules for private conversations. Access is based only on participation: every method that
 * reads or writes a conversation first checks that the user is a participant.
 */
@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;

    public ConversationService(ConversationRepository conversationRepository,
                               ConversationParticipantRepository participantRepository,
                               MessageRepository messageRepository,
                               NotificationService notificationService,
                               ApplicationEventPublisher eventPublisher) {
        this.conversationRepository = conversationRepository;
        this.participantRepository = participantRepository;
        this.messageRepository = messageRepository;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Creates a conversation between the given users. The caller decides who may talk to each other:
     * the contact feature calls this for an accepted request, the future application feature can call
     * it with the applicant and all members of the responsible recruiting team.
     */
    @Transactional
    public Conversation create(Collection<User> users) {
        Conversation conversation = conversationRepository.save(new Conversation());
        participantRepository.saveAll(users.stream()
                .map(user -> new ConversationParticipant(conversation.getId(), user))
                .toList());
        return conversation;
    }

    /** Lists all conversations of the user, the most recently used first. */
    @Transactional(readOnly = true)
    public List<ConversationSummary> getConversations(Long userId) {
        Map<Long, List<ConversationParticipant>> participants = participantRepository.findForConversationsOf(userId)
                .stream()
                .collect(Collectors.groupingBy(ConversationParticipant::getConversationId));
        Map<Long, Message> latestMessages = messageRepository.findLatest(participants.keySet()).stream()
                .collect(Collectors.toMap(Message::getConversationId, message -> message));
        Map<Long, Long> unreadCounts = messageRepository.countUnread(userId).stream()
                .collect(Collectors.toMap(UnreadCount::conversationId, UnreadCount::count));

        return participants.entrySet().stream()
                .map(entry -> new ConversationSummary(
                        entry.getKey(),
                        otherUsers(entry.getValue(), userId),
                        latestMessages.get(entry.getKey()),
                        unreadCounts.getOrDefault(entry.getKey(), 0L)))
                .sorted(Comparator.comparing(this::lastMessageId)
                        .thenComparing(ConversationSummary::id)
                        .reversed())
                .toList();
    }

    /**
     * Returns one page of the stored history, oldest message first.
     *
     * @param beforeId only messages older than this id, or null for the newest page
     */
    @Transactional(readOnly = true)
    public List<Message> getMessages(Long userId, Long conversationId, Long beforeId) {
        requireParticipant(participantRepository.findByConversation(conversationId), userId, conversationId);
        long before = beforeId == null ? Long.MAX_VALUE : beforeId;
        return messageRepository.findTop50ByConversationIdAndIdLessThanOrderByIdDesc(conversationId, before)
                .reversed();
    }

    /** Stores a message, pushes it to all participants and notifies everybody except the sender. */
    @Transactional
    public Message sendMessage(Long senderId, Long conversationId, String content) {
        List<ConversationParticipant> participants = participantRepository.findByConversation(conversationId);
        ConversationParticipant sender = requireParticipant(participants, senderId, conversationId);

        Message message = messageRepository.save(new Message(conversationId, senderId, content.trim()));

        for (ConversationParticipant participant : participants) {
            Long participantId = participant.getUser().getId();
            // The sender gets the message too, because the chat may be open in several browser tabs
            eventPublisher.publishEvent(new RealtimeEvent(
                    participantId, WebSocketConfig.MESSAGES_QUEUE, MessageResponse.from(message)));
            if (!participantId.equals(senderId)) {
                notificationService.notifyUser(participantId, NotificationType.MESSAGE,
                        "New message from " + sender.getUser().getFullName(), conversationId);
            }
        }
        return message;
    }

    /** Marks all messages of the conversation and the related notification as read. */
    @Transactional
    public void markRead(Long userId, Long conversationId) {
        ConversationParticipant participant = requireParticipant(
                participantRepository.findByConversation(conversationId), userId, conversationId);
        messageRepository.findFirstByConversationIdOrderByIdDesc(conversationId)
                .ifPresent(latest -> participant.markReadUpTo(latest.getId()));
        notificationService.markReadByReference(userId, NotificationType.MESSAGE, conversationId);
    }

    /** Conversations without messages are sorted to the end. */
    private long lastMessageId(ConversationSummary summary) {
        return summary.lastMessage() == null ? 0 : summary.lastMessage().getId();
    }

    private List<User> otherUsers(List<ConversationParticipant> participants, Long userId) {
        return participants.stream()
                .map(ConversationParticipant::getUser)
                .filter(user -> !user.getId().equals(userId))
                .toList();
    }

    /** Throws the same exception for foreign and missing conversations, so ids cannot be probed. */
    private ConversationParticipant requireParticipant(
            List<ConversationParticipant> participants, Long userId, Long conversationId) {
        return participants.stream()
                .filter(participant -> participant.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new ConversationNotFoundException(conversationId));
    }
}
