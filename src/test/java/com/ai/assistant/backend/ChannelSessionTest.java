package com.ai.assistant.backend;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.CallSession;
import com.ai.assistant.backend.repository.CallSessionRepository;
import com.ai.assistant.backend.response.CallSessionResponse;
import com.ai.assistant.backend.service.CallSessionService;
import com.ai.assistant.backend.service.DashboardNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChannelSessionTest {

    @Mock
    private CallSessionRepository callSessionRepository;

    @Mock
    private DashboardNotifier dashboardNotifier;

    @Spy
    private DtoConverter dtoConverter = new DtoConverter();

    @InjectMocks
    private CallSessionService callSessionService;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Creates call session with WHATSAPP channel type")
    void testCreateWhatsAppCallSession() {
        when(callSessionRepository.save(any(CallSession.class))).thenAnswer(i -> {
            CallSession s = i.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        CallSessionResponse response = callSessionService.createSession(
                tenantId,
                "+15551234567",
                CallSession.ChannelType.WHATSAPP
        );

        assertNotNull(response);
        assertEquals("WHATSAPP", response.getChannel());
        assertEquals("+15551234567", response.getCallerPhone());
        assertEquals("ACTIVE", response.getStatus());
        assertNotNull(response.getSessionToken());
        verify(callSessionRepository).save(any(CallSession.class));
        verify(dashboardNotifier).notifyCallSessionUpdated(any());
    }

    @Test
    @DisplayName("Creates call session with BROWSER_VOICE and WEB_CHAT channels")
    void testCreateBrowserVoiceAndChatSessions() {
        when(callSessionRepository.save(any(CallSession.class))).thenAnswer(i -> {
            CallSession s = i.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        CallSessionResponse voice = callSessionService.createSession(tenantId, null, CallSession.ChannelType.BROWSER_VOICE);
        assertEquals("BROWSER_VOICE", voice.getChannel());

        CallSessionResponse chat = callSessionService.createSession(tenantId, "+15559998888", CallSession.ChannelType.WEB_CHAT);
        assertEquals("WEB_CHAT", chat.getChannel());
    }
}
