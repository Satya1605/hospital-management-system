package com.hospital.util;

/** Holds the currently signed-in user. */
public final class Session {
    private Session() {}

    public static int userId;
    public static String username;
    public static String fullName;
    public static String role;
    public static boolean mustChange;

    public static void start(int id, String user, String name, String r, boolean must) {
        userId = id; username = user; fullName = name; role = r; mustChange = must;
    }

    public static void clear() { userId = 0; username = null; fullName = null; role = null; mustChange = false; }

    public static boolean isAdmin() { return "ADMIN".equals(role); }
}
