package com.salon.booking;

/** Both fields optional. If staffId is omitted, a staff member assigned earlier is kept. */
public record ApproveRequest(Long staffId, Boolean force) {}
