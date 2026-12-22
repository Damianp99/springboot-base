package com.crud.springboot_base.mapper;

import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelMapperCrudEntityMapperTest {

    private final ModelMapper modelMapper = new ModelMapper();
    private final ModelMapperCrudEntityMapper<ItemEntity, CreateItemDto, UpdateItemDto, ItemResponseDto> mapper =
            new ModelMapperCrudEntityMapper<>(modelMapper, ItemEntity.class, ItemResponseDto.class);

    @Test
    void mapsCreateUpdatePatchAndResponseDtos() {
        ItemEntity created = mapper.toEntity(new CreateItemDto("Alpha", "alpha@example.com"));
        created.setId(42L);

        ItemResponseDto response = mapper.toDto(created);
        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getName()).isEqualTo("Alpha");
        assertThat(response.getEmail()).isEqualTo("alpha@example.com");

        mapper.patchEntity(new UpdateItemDto("Beta", null), created);
        assertThat(created.getName()).isEqualTo("Beta");
        assertThat(created.getEmail()).isEqualTo("alpha@example.com");

        mapper.updateEntity(new UpdateItemDto("Gamma", "gamma@example.com"), created);
        assertThat(created.getName()).isEqualTo("Gamma");
        assertThat(created.getEmail()).isEqualTo("gamma@example.com");
    }

    @Test
    void handlesNullInputsSafely() {
        ItemEntity entity = new ItemEntity(1L, "Keep", "keep@example.com");

        assertThat(mapper.toDto(null)).isNull();
        assertThat(mapper.toEntity(null)).isNull();
        mapper.updateEntity(null, entity);
        mapper.updateEntity(new UpdateItemDto("Ignored", null), null);
        mapper.patchEntity(null, entity);

        assertThat(entity.getName()).isEqualTo("Keep");
    }

    @Test
    void rejectsNullConstructorArguments() {
        assertThatThrownBy(() -> new ModelMapperCrudEntityMapper<>(null, ItemEntity.class, ItemResponseDto.class))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("modelMapper must not be null");
        assertThatThrownBy(() -> new ModelMapperCrudEntityMapper<>(modelMapper, null, ItemResponseDto.class))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("entityClass must not be null");
        assertThatThrownBy(() -> new ModelMapperCrudEntityMapper<>(modelMapper, ItemEntity.class, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("responseDtoClass must not be null");
    }

    @Test
    void factoryCreatesCrudEntityMapperAndDefaultThrowsUnsupported() {
        ModelMapperEntityMapperFactory factory = new ModelMapperEntityMapperFactory(modelMapper);
        CrudEntityMapper<ItemEntity, CreateItemDto, UpdateItemDto, ItemResponseDto> created =
                factory.createCrud(ItemEntity.class, ItemResponseDto.class);
        assertThat(created).isInstanceOf(ModelMapperCrudEntityMapper.class);

        EntityMapperFactory minimalFactory = new EntityMapperFactory() {
            @Override
            public <E, D> EntityMapper<E, D> create(Class<E> entityClass, Class<D> dtoClass) {
                return null;
            }
        };
        assertThatThrownBy(() -> minimalFactory.createCrud(ItemEntity.class, ItemResponseDto.class))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    public static class ItemEntity {
        private Long id;
        private String name;
        private String email;

        public ItemEntity() {
        }

        public ItemEntity(Long id, String name, String email) {
            this.id = id;
            this.name = name;
            this.email = email;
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
    }

    public static class CreateItemDto {
        private String name;
        private String email;

        public CreateItemDto() {
        }

        public CreateItemDto(String name, String email) {
            this.name = name;
            this.email = email;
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
    }

    public static class UpdateItemDto {
        private String name;
        private String email;

        public UpdateItemDto() {
        }

        public UpdateItemDto(String name, String email) {
            this.name = name;
            this.email = email;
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
    }

    public static class ItemResponseDto {
        private Long id;
        private String name;
        private String email;

        public ItemResponseDto() {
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
    }
}
