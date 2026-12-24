package com.vintact.vintact.domain;

import java.util.List;

public record CustomerInsight(Long id, String name, String code, String explicitPreferences, List<String> tags, boolean hasHistory) { }
