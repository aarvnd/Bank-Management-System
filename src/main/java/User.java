// User Model Class
class User {
    private int userId;
    private String username;
    private String fullName;
    private String userType;

    public User(int userId, String username, String fullName, String userType) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.userType = userType;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getUserType() { return userType; }
    public boolean isAdmin() { return "ADMIN".equals(userType); }
}
