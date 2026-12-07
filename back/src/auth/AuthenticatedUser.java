public record AuthenticatedUser(String username, Role role) {
    public AuthenticatedUser {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be blank.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null.");
        }
    }

    public String initials() {
        if (role == Role.GUEST) {
            return "G";
        }
        String[] parts = username.split("[._-]+");
        StringBuilder result = new StringBuilder(2);
        for (String part : parts) {
            if (!part.isEmpty()) {
                result.append(Character.toUpperCase(part.charAt(0)));
                if (result.length() == 2) {
                    break;
                }
            }
        }
        if (result.length() == 1) {
            result.append(Character.toUpperCase(username.charAt(username.length() - 1)));
        }
        return result.toString();
    }
}
