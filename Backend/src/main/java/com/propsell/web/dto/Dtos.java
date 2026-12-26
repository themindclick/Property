package com.propsell.web.dto;

import java.util.List;
import java.util.Map;

/**
 * The JSON shapes of the API. They match the objects the React frontend already uses
 * (src/data/*.js), so connecting the frontend means replacing mock data with fetch calls, not rewriting UI.
 */
public final class Dtos {
    private Dtos() {
    }

    // ---- properties
    public record PropertyRequest(String type, String title, String location, Double priceM, Integer beds,
                                  Integer baths, Double areaSqft, Double perches, String description, String image) {
    }

    public record PropertyResponse(String id, String type, String title, String location, Double priceM, Integer beds,
                                   Integer baths, Double areaSqft, Double perches, Integer aiMatch,
                                   String description, String image, long createdAt) {
    }

    // ---- AI helpers
    public record CopywriterRequest(String type, String title, String location, Double priceM, Integer beds,
                                    Integer baths, Double areaSqft, Double perches, Integer variant) {
    }

    public record ExtractRequest(String text) {
    }

    public record ExtractResponse(Map<String, String> found, int count) {
    }

    // ---- inbox
    public record MessageDto(String id, String from, String text, String time, String sentAt, String status) {
    }

    public record ProfileDto(String label, String value) {
    }

    public record ListingDto(String id, String title, String price, int match, String kind) {
    }

    public record ActivityDto(String id, String type, String title, String detail) {
    }

    public record ConversationResponse(String id, String name, String initials, String avatarTone, String phone,
                                       String lastSeen, boolean online, String urgency, int buyIntent,
                                       String property, String preview, String time, boolean unread,
                                       boolean aiActive, boolean typing, boolean buyerTyping, String startedAt,
                                       String channel, List<MessageDto> messages, List<ProfileDto> profile,
                                       List<ListingDto> listings, List<ActivityDto> activity) {
    }

    public record InboxSummaryResponse(long waiting, long active, long hot) {
    }

    public record TextRequest(String text) {
    }

    public record AiToggleRequest(boolean active) {
    }

    // ---- visits
    public record VisitRequest(String buyerId, String buyerName, String property, String date, String time,
                               String status) {
    }

    public record VisitPatch(String property, String date, String time, String status) {
    }

    public record VisitResponse(String id, String buyerId, String buyerName, String property, String date,
                                String time, String status, String urgency) {
    }

    // ---- automation
    public record StepDto(String id, String kind, String title, String description, String stat, boolean enabled,
                          int waitDays, boolean trigger) {
    }

    public record SettingsDto(boolean pauseOnHuman, boolean quietHours, boolean optimizedTiming) {
    }

    public record StatDto(String label, String value) {
    }

    public record WorkflowRequest(List<StepDto> steps, SettingsDto settings) {
    }

    public record WorkflowResponse(String id, String name, List<StepDto> steps, SettingsDto settings,
                                   String lastEditedAt, boolean dirty, String status, List<StatDto> last30Days) {
    }

    // ---- dashboard
    public record StatCardDto(String id, String label, String value, String note, String icon, String tone) {
    }

    public record DayPointDto(String day, int total, int qualified) {
    }

    public record PriorityChatDto(String id, String name, String initials, String avatarTone, String lastMessage,
                                  String urgency) {
    }

    public record UserDto(String name, String firstName, String initials, String role, String branch) {
    }

    public record NavCountsDto(long unreadChats, long upcomingVisits) {
    }

    public record AiEngineDto(boolean online, String provider) {
    }

    public record SalesActivityDto(List<DayPointDto> thisWeek, List<DayPointDto> lastWeek) {
    }

    public record DashboardResponse(UserDto user, List<StatCardDto> stats, SalesActivityDto salesActivity,
                                    List<PriorityChatDto> priorityChats, NavCountsDto navCounts, AiEngineDto aiEngine) {
    }

    // ---- public website chat
    public record WebChatRequest(String sessionId, String name, String message) {
    }

    public record WebChatMessage(String from, String text, String sentAt) {
    }

    public record WebChatResponse(String conversationId, List<WebChatMessage> replies, boolean humanTakeover) {
    }

    // ---- misc
    public record UploadResponse(String url) {
    }

    public record SimulateWhatsAppRequest(String from, String name, String text) {
    }

    public record ErrorResponse(int status, String message, Map<String, String> errors) {
    }
}
