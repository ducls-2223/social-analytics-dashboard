package com.socialanalytics.dashboard.excel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.support.ExcelTestSupport;
import com.socialanalytics.dashboard.entity.SocialProvider;

class ExcelReaderWriterTest {

    private final ExcelReader reader = new ExcelReader();
    private final ExcelWriter writer = new ExcelWriter();

    static class SampleRow {

        @ExcelColumn(name = "Name", order = 1)
        private String name;

        @ExcelColumn(name = "Count", order = 2)
        private long count;

        @ExcelColumn(name = "Active", order = 3)
        private boolean active;

        @ExcelColumn(name = "Moment", order = 4)
        private Instant moment;

        SampleRow() {
        }

        SampleRow(String name, long count, boolean active, Instant moment) {
            this.name = name;
            this.count = count;
            this.active = active;
            this.moment = moment;
        }
    }

    @Test
    void writeThenReadRoundTripsEverySupportedType() {
        SampleRow original = new SampleRow("first", 42, true, Instant.parse("2026-08-13T09:30:00Z"));

        byte[] bytes = writer.write("Data", SampleRow.class, List.of(original));
        List<ExcelRow<SampleRow>> rows = reader.read(new ByteArrayInputStream(bytes), SampleRow.class);

        assertThat(rows).hasSize(1);
        SampleRow parsed = rows.getFirst().value();
        assertThat(parsed.name).isEqualTo("first");
        assertThat(parsed.count).isEqualTo(42);
        assertThat(parsed.active).isTrue();
        assertThat(parsed.moment).isEqualTo(Instant.parse("2026-08-13T09:30:00Z"));
    }

    @Test
    void writeUsesDeclaredColumnOrderInHeader() {
        byte[] bytes = writer.write("Data", SampleRow.class, List.of());

        List<ExcelRow<SampleRow>> rows = reader.read(new ByteArrayInputStream(bytes), SampleRow.class);

        assertThat(rows).isEmpty();
        assertThat(ExcelSchema.fieldsOf(SampleRow.class))
                .extracting(ExcelField::name)
                .containsExactly("Name", "Count", "Active", "Moment");
    }

    @Test
    void readMapsRowsStraightIntoJpaEntityByReflection() {
        byte[] bytes = ExcelTestSupport.workbookOf(
                List.of("External Post ID", "Provider", "Content", "Posted At"),
                List.of(List.of("fb_1", "FACEBOOK", "hello", "2026-08-10T03:00:00Z")));

        List<ExcelRow<Post>> rows = reader.read(new ByteArrayInputStream(bytes), Post.class);

        Post post = rows.getFirst().value();
        assertThat(post.getExternalPostId()).isEqualTo("fb_1");
        assertThat(post.getProvider()).isEqualTo(SocialProvider.FACEBOOK);
        assertThat(post.getContent()).isEqualTo("hello");
        assertThat(post.getPostedAt()).isEqualTo(Instant.parse("2026-08-10T03:00:00Z"));
        assertThat(rows.getFirst().rowNumber()).isEqualTo(2);
    }

    @Test
    void readAcceptsHeaderNamesRegardlessOfCaseAndSpacing() {
        byte[] bytes = ExcelTestSupport.workbookOf(
                List.of("  external post id ", "PROVIDER", "content", "posted at"),
                List.of(List.of("tw_1", "twitter", "tweet", "2026-08-10T03:00:00Z")));

        List<ExcelRow<Post>> rows = reader.read(new ByteArrayInputStream(bytes), Post.class);

        assertThat(rows.getFirst().value().getProvider()).isEqualTo(SocialProvider.TWITTER);
    }

    @Test
    void readSkipsCompletelyBlankRows() {
        byte[] bytes = ExcelTestSupport.workbookOf(
                List.of("External Post ID", "Provider", "Content", "Posted At"),
                List.of(
                        List.of("fb_1", "FACEBOOK", "hello", "2026-08-10T03:00:00Z"),
                        List.of("", "", "", ""),
                        List.of("fb_2", "FACEBOOK", "world", "2026-08-11T03:00:00Z")));

        assertThat(reader.read(new ByteArrayInputStream(bytes), Post.class)).hasSize(2);
    }

    @Test
    void readFailsWhenARequiredColumnIsMissing() {
        byte[] bytes = ExcelTestSupport.workbookOf(
                List.of("External Post ID", "Provider"),
                List.of(List.of("fb_1", "FACEBOOK")));

        assertThatThrownBy(() -> reader.read(new ByteArrayInputStream(bytes), Post.class))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("Missing required column(s)")
                .hasMessageContaining("Content")
                .hasMessageContaining("Posted At");
    }

    @Test
    void readReportsRowAndColumnWhenNumberCannotBeParsed() {
        byte[] bytes = ExcelTestSupport.workbookOf(
                List.of("Name", "Count", "Active", "Moment"),
                List.of(List.of("first", "not-a-number", "true", "2026-08-13T09:30:00Z")));

        assertThatThrownBy(() -> reader.read(new ByteArrayInputStream(bytes), SampleRow.class))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("Row 2")
                .hasMessageContaining("Count");
    }

    @Test
    void readReportsUnknownEnumValue() {
        byte[] bytes = ExcelTestSupport.workbookOf(
                List.of("External Post ID", "Provider", "Content", "Posted At"),
                List.of(List.of("ig_1", "INSTAGRAM", "hello", "2026-08-10T03:00:00Z")));

        assertThatThrownBy(() -> reader.read(new ByteArrayInputStream(bytes), Post.class))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("Provider");
    }

    @Test
    void schemaRejectsTypeWithoutAnnotatedFields() {
        assertThatThrownBy(() -> ExcelSchema.fieldsOf(Object.class))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("No @ExcelColumn field");
    }
}
