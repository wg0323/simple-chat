package com.simplechat.server.ws.registry;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 本机会话订阅表单元测试。
 */
class LocalSubscriptionRegistryTest {

    private final LocalSubscriptionRegistry registry = new LocalSubscriptionRegistry();

    @Test
    void should_trackUsersByConversation_when_addUser() {
        registry.addUser(1L, List.of(10L, 11L));
        registry.addUser(2L, List.of(11L));

        assertEquals(Set.of(1L, 2L), registry.usersOf(11L));
        assertEquals(Set.of(1L), registry.usersOf(10L));
    }

    @Test
    void should_removeSubscriptions_when_removeUser() {
        registry.addUser(1L, List.of(10L, 11L));
        registry.addUser(2L, List.of(11L));

        registry.removeUser(1L);

        assertEquals(Set.of(2L), registry.usersOf(11L));
        assertTrue(registry.usersOf(10L).isEmpty());
    }

    @Test
    void should_ignoreMember_when_userNotConnectedLocally() {
        registry.addMember(10L, 9L);

        assertTrue(registry.usersOf(10L).isEmpty());
    }

    @Test
    void should_addAndRemoveMember_when_userConnectedLocally() {
        registry.addUser(1L, List.of(10L));

        registry.addMember(11L, 1L);
        assertEquals(Set.of(1L), registry.usersOf(11L));

        registry.removeMember(11L, 1L);
        assertTrue(registry.usersOf(11L).isEmpty());
    }
}
