package com.ht.robotvacuumapp.api.dto;

public final class RobotRequest {
    private final String name;
    private final String pairCode;
    private final UserReference user;

    public RobotRequest(String name, String pairCode, Long userId) {
        this.name = name;
        this.pairCode = pairCode;
        this.user = userId == null ? null : new UserReference(userId);
    }

    public String getName() {
        return name;
    }

    public String getPairCode() {
        return pairCode;
    }

    public Long getUserId() {
        return user == null ? null : user.id;
    }

    private static final class UserReference {
        private final long id;
        UserReference(long id) {
            this.id = id;
        }
    }
}
