package com.aics.admin.service;

import com.aics.admin.dto.StatsOverview;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.common.AuthContext;
import com.aics.common.LoginUser;
import com.aics.ticket.mapper.TicketMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock
    private ChatSessionMapper sessionMapper;
    @Mock
    private TicketMapper ticketMapper;
    @InjectMocks
    private StatsService statsService;

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    @Test
    void shouldAggregateCurrentEnterpriseStats() {
        AuthContext.set(new LoginUser(1L, 9L, "admin", "ADMIN"));
        when(sessionMapper.selectCount(any())).thenReturn(10L, 2L, 3L);
        when(ticketMapper.selectCount(any())).thenReturn(8L, 2L, 2L, 4L);
        when(ticketMapper.selectObjs(any())).thenReturn(List.of(new BigDecimal("4.5")));

        StatsOverview overview = statsService.overview();

        assertEquals(10, overview.totalSessions());
        assertEquals(2, overview.waitingHumanSessions());
        assertEquals(3, overview.humanSessions());
        assertEquals(8, overview.totalTickets());
        assertEquals(4, overview.resolvedTickets());
        assertEquals(4.5, overview.averageRating());
    }
}
