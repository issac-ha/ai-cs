package com.aics.admin.dto;

public record StatsOverview(long totalSessions,
                            long waitingHumanSessions,
                            long humanSessions,
                            long totalTickets,
                            long pendingTickets,
                            long processingTickets,
                            long resolvedTickets,
                            double averageRating) {
}
