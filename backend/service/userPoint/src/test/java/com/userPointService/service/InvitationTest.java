package com.userPointService.service;

import com.common.configurations.encrypt.EncryptDecryptConverter;
import com.common.data.user.FiglioLink;
import com.common.data.user.UserPoint;
import com.common.structure.messages.ForbiddenMessages;
import com.userPointService.repository.UserPointRepository;
import java.time.Instant;
import java.util.List;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvitationTest {
    @Test void pendingOrMissingLinksDoNotAuthorizeAccess() {
        var repo = mock(UserPointRepository.class);
        var access = new UserPointAccessService(repo, mock(ForbiddenMessages.class));
        var converter = mock(EncryptDecryptConverter.class);
        when(converter.safeDecrypt(anyString())).thenAnswer(i -> i.getArgument(0));
        when(converter.convert(anyString())).thenAnswer(i -> i.getArgument(0));
        ReflectionTestUtils.setField(access, "encryptDecryptConverter", converter);
        String owner = "parent@example.invalid", child = "child@example.invalid";
        UserPoint parent = new UserPoint();
        parent.setEmail(owner);
        when(repo.findAllParentsHavingChildInEmailFigli(child)).thenReturn(List.of(parent));
        assertTrue(access.canAccess(child, child));
        assertFalse(access.canAccess(owner, child));
        var invite = new FiglioLink(child, false);
        parent.setFigliLinks(List.of(invite));
        assertFalse(access.canAccess(owner, child));
        invite.setCheck(true);
        assertTrue(access.canAccess(owner, child));
    }

    @Test void onlyPendingDatedLinksExpire() {
        var now = Instant.now();
        var link = new FiglioLink("demo", false);
        assertFalse(link.expiredAt(now));
        assertTrue(link.expiredAt(now.plusSeconds(31 * 86400)));
        link.setPendingUntil(null);
        assertFalse(link.expiredAt(now));
        link.setPendingUntil(Date.from(now));
        link.setCheck(true);
        assertFalse(link.expiredAt(now));
    }
}
