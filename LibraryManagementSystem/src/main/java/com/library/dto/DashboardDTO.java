package com.library.dto;

/** Aggregate counts for the dashboard. */
public record DashboardDTO(int books, int members, int borrowed, int overdue) {}
