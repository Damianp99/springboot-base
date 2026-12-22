package com.crud.springboot_base.mapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PatchUtilsTest {

    @Nested
    @DisplayName("POJO sources")
    class PojoSources {

        @Test
        void copiesOnlyNonNullPropertiesAndLeavesNullFieldsUntouched() {
            TargetEntity target = new TargetEntity(10L, "Original", "orig@example.com", 5);
            PatchPojo patch = new PatchPojo(null, "Patched", null, 8);

            PatchUtils.copyNonNullProperties(patch, target);

            assertThat(target.getId()).isEqualTo(10L);
            assertThat(target.getName()).isEqualTo("Patched");
            assertThat(target.getEmail()).isEqualTo("orig@example.com");
            assertThat(target.getCount()).isEqualTo(8);
        }

        @Test
        void ignoresUnknownAndIncompatibleProperties() {
            TargetEntity target = new TargetEntity(1L, "Keep", "keep@example.com", 3);
            MismatchedPatch patch = new MismatchedPatch("not-a-number", "ignored-extra");

            PatchUtils.copyNonNullProperties(patch, target);

            assertThat(target.getCount()).isEqualTo(3);
            assertThat(target.getName()).isEqualTo("Keep");
        }
    }

    @Nested
    @DisplayName("Record sources and field-only targets")
    class RecordAndFieldOnly {

        @Test
        void copiesNonNullComponentsFromJavaRecord() {
            TargetEntity target = new TargetEntity(2L, "Old", "old@example.com", 1);
            PatchRecord patch = new PatchRecord(null, "FromRecord", null);

            PatchUtils.copyNonNullProperties(patch, target);

            assertThat(target.getId()).isEqualTo(2L);
            assertThat(target.getName()).isEqualTo("FromRecord");
            assertThat(target.getEmail()).isEqualTo("old@example.com");
        }

        @Test
        void fallsBackToFieldAccessWhenTargetHasNoSetter() {
            FieldOnlyTarget target = new FieldOnlyTarget(1L, "Initial");
            PatchRecord patch = new PatchRecord(null, "UpdatedViaField", null);

            PatchUtils.copyNonNullProperties(patch, target);

            assertThat(target.readId()).isEqualTo(1L);
            assertThat(target.readName()).isEqualTo("UpdatedViaField");
        }
    }

    @Test
    void handlesNullSourceOrNullTargetSafely() {
        TargetEntity target = new TargetEntity(1L, "Safe", "safe@example.com", 2);

        PatchUtils.copyNonNullProperties(null, target);
        PatchUtils.copyNonNullProperties(new PatchPojo(null, "Ignored", null, null), null);

        assertThat(target.getName()).isEqualTo("Safe");
    }

    public static class TargetEntity {
        private Long id;
        private String name;
        private String email;
        private int count;

        public TargetEntity(Long id, String name, String email, int count) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.count = count;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }
    }

    public static class PatchPojo {
        private final Long id;
        private final String name;
        private final String email;
        private final Integer count;

        public PatchPojo(Long id, String name, String email, Integer count) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.count = count;
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getEmail() {
            return email;
        }

        public Integer getCount() {
            return count;
        }
    }

    public static class MismatchedPatch {
        private final String count;
        private final String extraField;

        public MismatchedPatch(String count, String extraField) {
            this.count = count;
            this.extraField = extraField;
        }

        public String getCount() {
            return count;
        }

        public String getExtraField() {
            return extraField;
        }
    }

    private record PatchRecord(Long id, String name, String email) {
    }

    private static class FieldOnlyTarget {
        private final Long id;
        private String name;

        private FieldOnlyTarget(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        Long readId() {
            return id;
        }

        String readName() {
            return name;
        }
    }
}
