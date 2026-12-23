package com.studytrack.api.catalog;

import java.util.List;

/** The text an admin pastes into an AI chat to get questions back in the import format. */
final class QuestionBankPrompt {
    private QuestionBankPrompt() {
    }

    /** One subtopic that needs questions. */
    record Wanted(String path, List<String> existing) {
    }

    static String write(String track, String topic, List<Wanted> wanted) {
        StringBuilder prompt = new StringBuilder("""
                Write study questions for people preparing for work and interviews in this role.

                For EACH subtopic below write one EASY, one MEDIUM and one HARD question. Mix the types across the list:
                THEORY, MULTIPLE_CHOICE, CODE_OUTPUT, CODING, SCENARIO. Use CODE_OUTPUT and CODING only where the
                subtopic involves code. Be technically exact and leave out anything you are not sure of. A question
                that refers to code must contain that code between ``` lines.

                Answer with ONLY a JSON array, no other text, one object per question:
                {"track": "", "topic": "", "subtopic": "", "type": "THEORY", "difficulty": "EASY", "question": "",
                 "options": [], "correctOption": null, "answer": "", "explanation": "", "code": ""}
                - track, topic, subtopic: copy exactly as written below
                - options: four for MULTIPLE_CHOICE with exactly one right, otherwise []
                - correctOption: position of the right option counting from 0, otherwise null
                - answer: 1 to 3 sentences to say in an interview
                - explanation: why, and common mistakes
                - code: a small example without ``` lines, or ""

                """);
        prompt.append("track: ").append(track).append("\ntopic: ").append(topic).append("\nsubtopics:\n");
        for (Wanted each : wanted) {
            prompt.append("- ").append(each.path()).append('\n');
            each.existing().forEach(question -> prompt.append("    already asked: ")
                    .append(question.replaceAll("\\s+", " ")).append('\n'));
        }
        return prompt.toString();
    }
}
