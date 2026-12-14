package com.aics.ticket.service;

import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.common.LoginUser;
import com.aics.ticket.dto.CreateTicketRequest;
import com.aics.ticket.entity.TicketEntity;
import com.aics.ticket.mapper.TicketMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketMapper ticketMapper;
    @Mock
    private ChatSessionMapper sessionMapper;
    @InjectMocks
    private TicketService ticketService;

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    @Test
    void shouldCreatePendingTicketForClaimedSession() {
        AuthContext.set(new LoginUser(7L, 9L, "agent", "AGENT"));
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(30L);
        session.setEnterpriseId(9L);
        session.setStatus("HUMAN");
        session.setAssignedAgentId(7L);
        when(sessionMapper.selectOne(any())).thenReturn(session);
        when(ticketMapper.selectCount(any())).thenReturn(0L);
        when(ticketMapper.insert(any(TicketEntity.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, TicketEntity.class).setId(1L);
            return 1;
        });

        TicketEntity ticket = ticketService.create(new CreateTicketRequest(
                30L, "退货问题", "客户要求退货", "HIGH"));

        assertEquals("PENDING", ticket.getStatus());
        assertEquals(7L, ticket.getAssigneeId());
        assertEquals(18, ticket.getTicketNo().length());
    }

    @Test
    void shouldRejectSkippingTicketStatus() {
        AuthContext.set(new LoginUser(7L, 9L, "agent", "AGENT"));
        TicketEntity ticket = new TicketEntity();
        ticket.setId(1L);
        ticket.setEnterpriseId(9L);
        ticket.setAssigneeId(7L);
        ticket.setStatus("PENDING");
        when(ticketMapper.selectOne(any())).thenReturn(ticket);

        assertThrows(BizException.class, () -> ticketService.changeStatus(1L, "RESOLVED"));
        verify(ticketMapper, never()).updateById(any(TicketEntity.class));
    }

    @Test
    void shouldEvaluateResolvedTicketOnce() {
        TicketEntity ticket = new TicketEntity();
        ticket.setTicketNo("TK123");
        ticket.setStatus("RESOLVED");
        when(ticketMapper.selectOne(any())).thenReturn(ticket);

        TicketEntity evaluated = ticketService.evaluate("TK123", 5, "解决很快");

        assertEquals(5, evaluated.getRating());
        verify(ticketMapper).updateById(ticket);
    }
}
