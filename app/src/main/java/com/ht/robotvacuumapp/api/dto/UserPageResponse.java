package com.ht.robotvacuumapp.api.dto;

import java.util.List;

public class UserPageResponse {
    private List<UserDto> content;
    private boolean last;

    public List<UserDto> getContent() {
        return content;
    }

    public boolean getLast() {
        return last;
    }
}
