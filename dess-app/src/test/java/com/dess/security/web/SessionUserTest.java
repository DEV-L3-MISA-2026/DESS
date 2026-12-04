package com.dess.security.web;

import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionUserTest
{
    @Test
    void theAccountChipNamesTheStrongestRole()
    {
        assertEquals("Administrator", labelFor(RoleCatalog.admin()));
        assertEquals("Professor", labelFor(RoleCatalog.professor()));
        assertEquals("Student", labelFor(RoleCatalog.student()));
    }

    @Test
    void anAccountWithoutARoleStillHasALabel()
    {
        UserAccount account = new UserAccount("u-1", "member", "Member Person", "hash",
                true, Set.of());

        assertEquals("Member", SessionUser.from(account).getRoleLabel());
    }

    private static String labelFor(Role role)
    {
        UserAccount account = new UserAccount("u-1", "person", "Person Name", "hash", true,
                Set.of(role));

        return SessionUser.from(account).getRoleLabel();
    }
}
