package com.hcl.j11.entity.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Oracle has no TIME type: start times are stored as VARCHAR2(5) "HH:mm",
 * which is also the exact format the Angular client sends and displays.
 */
@Converter
public class LocalTimeStringConverter implements AttributeConverter<LocalTime, String> {

    public static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public String convertToDatabaseColumn(LocalTime value) {
        return value == null ? null : value.format(HH_MM);
    }

    @Override
    public LocalTime convertToEntityAttribute(String dbValue) {
        return dbValue == null ? null : LocalTime.parse(dbValue, HH_MM);
    }
}
