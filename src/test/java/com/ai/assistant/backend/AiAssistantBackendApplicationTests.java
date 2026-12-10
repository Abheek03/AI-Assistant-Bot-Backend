package com.ai.assistant.backend;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

/**
 * Master Test Suite
 *
 * Runs all unit and integration test suites across the application from one place.
 * Simply click the green "Run" button next to this class in your IDE.
 */
@Suite
@SuiteDisplayName("AI Assistant Backend - Master Test Suite")
@SelectClasses({
        ReservationServiceTest.class,
        AvailabilityServiceTest.class,
        WaitlistServiceTest.class,
        ToolExecutorTest.class,
        AiRouterServiceTest.class,
        ChannelSessionTest.class,
        PromptBuilderTest.class,
        GeminiServiceTest.class,
        GroqLiveIntegrationTest.class
})
public class AiAssistantBackendApplicationTests {
}
