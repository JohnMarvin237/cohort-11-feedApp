package com.bptn.feedApp.domain;

// Body of POST /profile/generate-avatar: {"prompt": "A robotic owl wearing glasses"}
public record AvatarRequest(String prompt) {
}