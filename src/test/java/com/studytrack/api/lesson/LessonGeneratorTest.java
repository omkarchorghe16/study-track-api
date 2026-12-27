package com.studytrack.api.lesson;

import com.studytrack.api.lesson.LessonDtos.LessonSection;
import com.studytrack.api.lesson.LessonDtos.LessonSectionKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LessonGeneratorTest {
    private static List<LessonSection> read(String sections) {
        return LessonGenerator.readStored(LessonGenerator.parse("{\"sections\":[" + sections + "]}")).sections();
    }

    @Test
    void keepsOnlyWhatTheKindUses() {
        LessonSection table = read("""
                {"title":" Map or List ","kind":"TABLE","text":"","items":["x"],"headers":["Aspect","Map"],
                 "rows":[["Order","None"],["too short"]],"language":"java","code":"int a;","arrows":[]}""").getFirst();

        assertThat(table.title()).isEqualTo("Map or List");
        assertThat(table.rows()).containsExactly(List.of("Order", "None"));
        assertThat(table.items()).isEmpty();
        assertThat(table.code()).isEmpty();
    }

    @Test
    void keepsTheIndentOfCode() {
        LessonSection code = read("{\"title\":\"\",\"kind\":\"CODE\",\"language\":\" Java \",\"code\":\"  int a;\\n\"}").getFirst();

        assertThat(code.code()).isEqualTo("  int a;");
        assertThat(code.language()).isEqualTo("java");
    }

    @Test
    void leavesOutArrowsThatLeadNowhereAndShortensLongBoxes() {
        LessonSection diagram = read("""
                {"title":"Flow","kind":"DIAGRAM","arrows":[{"from":"Key","to":"Hash","label":null},{"from":"Key","to":"Key","label":""},
                 {"from":"Hash","to":"","label":""},{"from":"Hash","to":"%s","label":""}]}""".formatted("b".repeat(60))).getFirst();

        assertThat(diagram.arrows()).hasSize(2);
        assertThat(diagram.arrows().getFirst().label()).isEmpty();
        assertThat(diagram.arrows().getLast().to()).hasSize(LessonGenerator.MAX_BOX_LENGTH);
    }

    @Test
    void aSectionWithoutItsPartIsShownAsTextOrLeftOut() {
        List<LessonSection> sections = read("""
                {"title":"A","kind":"DIAGRAM","text":"In words.","arrows":[]},{"title":"B","kind":"LIST","text":"","items":[" "]}""");

        assertThat(sections).hasSize(1);
        assertThat(sections.getFirst().kind()).isEqualTo(LessonSectionKind.TEXT);
    }

    @Test
    void refusesAnAnswerWithNothingToShow() {
        assertThatThrownBy(() -> read("null")).hasMessage("every section is empty");
        assertThatThrownBy(() -> LessonGenerator.parse("{}")).hasMessage("there are no sections");
        assertThatThrownBy(() -> LessonGenerator.parse("Sure!")).hasMessage("not valid JSON");
    }
}
