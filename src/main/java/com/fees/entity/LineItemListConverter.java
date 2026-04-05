package com.fees.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;

@Converter
public class LineItemListConverter implements AttributeConverter<List<LineItem>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<LineItem>> TYPE_REF = new TypeReference<>() {};

    @Override
    public String convertToDatabaseColumn(List<LineItem> items) {
        try {
            return MAPPER.writeValueAsString(items == null ? new ArrayList<>() : items);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize line items", e);
        }
    }

    @Override
    public List<LineItem> convertToEntityAttribute(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return MAPPER.readValue(json, TYPE_REF);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize line items", e);
        }
    }
}
