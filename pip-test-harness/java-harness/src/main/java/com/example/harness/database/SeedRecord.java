package com.example.harness.database;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;

@Getter
@Builder
public class SeedRecord {
    private final String tableName;
    private final Map<String, Object> columns;
}
