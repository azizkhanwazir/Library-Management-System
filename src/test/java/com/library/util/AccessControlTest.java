package com.library.util;

import com.library.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccessControlTest {
    @Test
    void onlyLibraryStaffCanChangeLibraryRecords() {
        assertTrue(AccessControl.canManageLibrary(user("ADMIN")));
        assertTrue(AccessControl.canManageLibrary(user("LIBRARIAN")));
        assertFalse(AccessControl.canManageLibrary(user("STUDENT")));
        assertFalse(AccessControl.canManageLibrary(null));
        assertThrows(SecurityException.class, () -> AccessControl.requireLibraryStaff(user("STUDENT")));
    }

    @Test
    void onlyAdministratorsCanManageAccounts() {
        assertTrue(AccessControl.canManageUsers(user("ADMIN")));
        assertFalse(AccessControl.canManageUsers(user("LIBRARIAN")));
        assertThrows(SecurityException.class, () -> AccessControl.requireAdmin(user("STUDENT")));
    }

    private User user(String role) {
        User user = new User();
        user.setRole(role);
        return user;
    }
}
