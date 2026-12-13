package security;

// Role-Based Access Control (RBAC): all the "who can do what" rules are here.
public class AccessControl {

    public static boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(Session.getRole());
    }

    public static boolean isOrganiser() {
        return "ORGANISER".equalsIgnoreCase(Session.getRole());
    }

    public static boolean isParticipant() {
        return "PARTICIPANT".equalsIgnoreCase(Session.getRole());
    }

    // Admins and organisers can create events
    public static boolean canCreateEvents() {
        return isAdmin() || isOrganiser();
    }

    // Admin: any event. Organiser: only their own events.
    // Used for update/delete, viewing an event's registrations and attendance.
    public static boolean canManageEvent(int organiserId) {
        return isAdmin() || (isOrganiser() && Session.getUserId() == organiserId);
    }

    // Admin: anyone. Participant: only themselves.
    // Used for registering and cancelling.
    public static boolean canRegisterOrCancel(int userId) {
        return isAdmin() || (isParticipant() && Session.getUserId() == userId);
    }

    // Admin: any profile. Everyone else: only their own.
    public static boolean canAccessProfile(int userId) {
        return isAdmin() || (Session.isLoggedIn() && Session.getUserId() == userId);
    }
}
