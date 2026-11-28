package com.bptn.feedApp.exception.domain;

// JSON sent back by POST /user/avatar/generate: {"picture": "data:image/jpeg;base64,..."}
// The avatar is only a preview: it is saved when the user chooses it (POST /user/update/avatar).
public record AvatarResponse(String picture) {
}