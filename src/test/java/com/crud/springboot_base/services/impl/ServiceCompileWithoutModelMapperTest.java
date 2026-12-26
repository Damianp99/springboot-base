package com.crud.springboot_base.services.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that subclasses of {@link BaseCrudServiceImpl} and {@link BaseServiceImpl}
 * compile when ModelMapper is completely absent from the compile classpath.
 */
class ServiceCompileWithoutModelMapperTest {

    private static final String CONSUMER_SOURCE = """
            package consumer;

            import com.crud.springboot_base.mapper.CrudEntityMapper;
            import com.crud.springboot_base.mapper.EntityMapper;
            import com.crud.springboot_base.services.impl.BaseCrudServiceImpl;
            import com.crud.springboot_base.services.impl.BaseServiceImpl;
            import org.springframework.data.jpa.repository.JpaRepository;

            public class ConsumerServices {

                public static class Item {
                    private Long id;
                    private String name;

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
                }

                public interface ItemRepository extends JpaRepository<Item, Long> {
                }

                /** Hand-written mapper with the same shape as a MapStruct mapper. */
                public static class ItemMapStructStyleMapper
                        implements CrudEntityMapper<Item, Item, Item, Item>, EntityMapper<Item, Item> {

                    @Override
                    public Item toDto(Item entity) {
                        Item dto = new Item();
                        dto.setId(entity.getId());
                        dto.setName(entity.getName());
                        return dto;
                    }

                    @Override
                    public Item toEntity(Item dto) {
                        Item entity = new Item();
                        entity.setId(dto.getId());
                        entity.setName(dto.getName());
                        return entity;
                    }

                    @Override
                    public void updateEntity(Item dto, Item entity) {
                        entity.setName(dto.getName());
                    }
                }

                public static class ItemCrudService extends BaseCrudServiceImpl<Item, Item, Item, Item, Long> {
                    public ItemCrudService(ItemRepository repository, ItemMapStructStyleMapper mapper) {
                        super(repository, mapper, Item.class, Item.class);
                    }
                }

                public static class ItemService extends BaseServiceImpl<Item, Item, Long> {
                    public ItemService(ItemRepository repository, ItemMapStructStyleMapper mapper) {
                        super(repository, mapper, Item.class, Item.class);
                    }
                }
            }
            """;

    private static final String MODEL_MAPPER_REFERENCE_SOURCE = """
            package consumer;

            public class UsesModelMapper {
                private org.modelmapper.ModelMapper mapper;
            }
            """;

    @TempDir
    Path tempDir;

    @Test
    void consumerSubclassesCompileWithoutModelMapperOnTheCompileClasspath() throws IOException {
        String classpath = classpathWithoutModelMapper();
        assertThat(classpath.toLowerCase(Locale.ROOT)).doesNotContain("modelmapper");

        CompilationResult consumer = compile("ConsumerServices", CONSUMER_SOURCE, classpath);

        assertThat(consumer.errors()).as(String.join("\n", consumer.errors())).isEmpty();
        assertThat(consumer.success()).isTrue();
        assertThat(tempDir.resolve("out/consumer/ConsumerServices$ItemCrudService.class")).exists();
        assertThat(tempDir.resolve("out/consumer/ConsumerServices$ItemService.class")).exists();
    }

    @Test
    void filteredClasspathReallyLacksModelMapper() throws IOException {
        CompilationResult reference = compile("UsesModelMapper", MODEL_MAPPER_REFERENCE_SOURCE,
                classpathWithoutModelMapper());

        assertThat(reference.success()).isFalse();
        assertThat(reference.errors()).anyMatch(error -> error.contains("org.modelmapper"));
    }

    private CompilationResult compile(String className, String source, String classpath) throws IOException {
        Path sourceDir = Files.createDirectories(tempDir.resolve("src/consumer"));
        Path outputDir = Files.createDirectories(tempDir.resolve("out"));
        Path sourceFile = sourceDir.resolve(className + ".java");
        Files.writeString(sourceFile, source, StandardCharsets.UTF_8);

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertThat(compiler).as("system Java compiler (a JDK is required to run this test)").isNotNull();

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        boolean success;
        try (StandardJavaFileManager fileManager =
                     compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjects(sourceFile.toFile());
            List<String> options = List.of("-classpath", classpath, "-d", outputDir.toString(), "-proc:none");
            success = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();
        }

        List<String> errors = diagnostics.getDiagnostics().stream()
                .filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR)
                .map(diagnostic -> diagnostic.getMessage(Locale.ROOT))
                .collect(Collectors.toList());
        return new CompilationResult(success, errors);
    }

    private static String classpathWithoutModelMapper() {
        List<String> entries = new ArrayList<>(Arrays.asList(
                System.getProperty("java.class.path").split(File.pathSeparator)));
        String surefireClasspath = System.getProperty("surefire.test.class.path");
        if (surefireClasspath != null) {
            entries.addAll(Arrays.asList(surefireClasspath.split(File.pathSeparator)));
        }
        return entries.stream()
                .filter(entry -> !Path.of(entry).getFileName().toString().toLowerCase(Locale.ROOT)
                        .contains("modelmapper"))
                .distinct()
                .collect(Collectors.joining(File.pathSeparator));
    }

    private record CompilationResult(boolean success, List<String> errors) {
    }
}
