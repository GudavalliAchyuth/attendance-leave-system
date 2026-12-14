package com.calibo.attendance.settings.entity;

import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;

@Entity
@Table(name = "system_settings", schema = "public")
public class SystemSetting {

    @Id
    @Column(
            name = "setting_key",
            nullable = false,
            length = 100,
            updatable = false
    )
    private String settingKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "setting_value",
            nullable = false,
            columnDefinition = "jsonb"
    )
    private Object settingValue;

    @Column(
            name = "description",
            columnDefinition = "text"
    )
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Generated(event = {
            EventType.INSERT,
            EventType.UPDATE
    })
    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant updatedAt;

    protected SystemSetting() {
    }

    public SystemSetting(
            String settingKey,
            Object settingValue,
            String description,
            User updatedBy) {

        ValidationUtils.requireNonBlank(
                settingKey, "Setting key"
        );

        this.settingKey = ValidationUtils.requireMaxLength(
                settingKey, 100, "Setting key"
        );

        this.settingValue = copyJsonValue(
                ValidationUtils.requireNonNull(
                        settingValue, "Setting value"
                )
        );

        this.description = description;
        this.updatedBy = updatedBy;
    }

    public String getSettingKey() {
        return settingKey;
    }

    public Object getSettingValue() {
        return copyJsonValue(settingValue);
    }

    public String getDescription() {
        return description;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateValue(
            Object settingValue,
            User updatedBy) {

        Object validatedValue = copyJsonValue(
                ValidationUtils.requireNonNull(
                        settingValue, "Setting value"
                )
        );

        User validatedUser =
                ValidationUtils.requireNonNull(
                        updatedBy, "Updated by"
                );

        this.settingValue = validatedValue;
        this.updatedBy = validatedUser;
    }

    public void updateDescription(
            String description,
            User updatedBy) {

        this.updatedBy = ValidationUtils.requireNonNull(
                updatedBy, "Updated by"
        );

        this.description = description;
    }

    private static Object copyJsonValue(Object value) {

        if (value == null
                || value instanceof String
                || value instanceof Boolean
                || value instanceof Integer
                || value instanceof Long
                || value instanceof Short
                || value instanceof Byte
                || value instanceof BigDecimal
                || value instanceof BigInteger) {

            return value;
        }

        if (value instanceof Double number) {

            ValidationUtils.requireCondition(
                    Double.isFinite(number),
                    "JSON number must be finite"
            );

            return number;
        }

        if (value instanceof Float number) {

            ValidationUtils.requireCondition(
                    Float.isFinite(number),
                    "JSON number must be finite"
            );

            return number;
        }

        if (value instanceof List<?> list) {

            List<Object> copy = new ArrayList<>();

            for (Object item : list) {
                copy.add(copyJsonValue(item));
            }

            return Collections.unmodifiableList(copy);
        }

        if (value instanceof Map<?, ?> map) {

            Map<String, Object> copy =
                    new LinkedHashMap<>();

            for (Map.Entry<?, ?> entry : map.entrySet()) {

                if (!(entry.getKey() instanceof String key)) {

                    throw new IllegalArgumentException(
                            "JSON object keys must be strings"
                    );
                }

                copy.put(
                        key,
                        copyJsonValue(entry.getValue())
                );
            }

            return Collections.unmodifiableMap(copy);
        }

        throw new IllegalArgumentException(
                "Unsupported JSON setting value type"
        );
    }
}