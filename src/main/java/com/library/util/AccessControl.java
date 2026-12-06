package com.library.util;

import com.library.model.User;

/** Central application authorization rules used by UI entry points and DAOs. */
public final class AccessControl {
    private AccessControl() {}

    public static boolean canManageLibrary(User user) {
        return hasRole(user, "ADMIN", "LIBRARIAN");
    }

    public static boolean canManageUsers(User user) {
        return hasRole(user, "ADMIN");
    }

    public static void requireLibraryStaff(User user) {
        if (!canManageLibrary(user)) {
            throw new SecurityException("Only administrators and librarians can change library records.");
        }
    }

    public static void requireAdmin(User user) {
        if (!canManageUsers(user)) {
            throw new SecurityException("Administrator access is required.");
        }
    }

    private static boolean hasRole(User user, String... roles) {
        if (user == null || user.getRole() == null) return false;
        for (String role : roles) {
            if (role.equalsIgnoreCase(user.getRole())) return true;
        }
        return false;
    }
}
