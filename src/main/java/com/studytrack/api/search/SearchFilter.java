package com.studytrack.api.search;

import com.studytrack.api.item.Difficulty;
import com.studytrack.api.item.QuestionKind;

/** Narrows a search; null means any. */
record SearchFilter(Difficulty difficulty, QuestionKind kind) {
}
