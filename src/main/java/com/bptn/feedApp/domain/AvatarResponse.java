package com.bptn.feedApp.domain;

// Answer of POST /profile/generate-avatar: the new profile picture (already saved) and the generations left today
public record AvatarResponse(String picture, int remainingGenerations) {
}