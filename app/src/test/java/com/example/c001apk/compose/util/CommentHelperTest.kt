package com.example.c001apk.compose.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CommentHelperTest {
    @Test
    fun resolveEditableReplaceRangeAppendsWhenNoSelectionExists() {
        assertEquals(
            EditableReplaceRange(0, 0),
            resolveEditableReplaceRange(length = 0, selectionStart = -1, selectionEnd = -1),
        )
        assertEquals(
            EditableReplaceRange(5, 5),
            resolveEditableReplaceRange(length = 5, selectionStart = -1, selectionEnd = -1),
        )
    }

    @Test
    fun resolveEditableReplaceRangeNormalizesReversedSelection() {
        assertEquals(
            EditableReplaceRange(1, 4),
            resolveEditableReplaceRange(length = 6, selectionStart = 4, selectionEnd = 1),
        )
        assertEquals(
            EditableReplaceRange(0, 6),
            resolveEditableReplaceRange(length = 6, selectionStart = 6, selectionEnd = 0),
        )
    }

    @Test
    fun resolveEditableReplaceRangePreservesValidCursorAndForwardSelection() {
        assertEquals(
            EditableReplaceRange(2, 2),
            resolveEditableReplaceRange(length = 5, selectionStart = 2, selectionEnd = 2),
        )
        assertEquals(
            EditableReplaceRange(1, 4),
            resolveEditableReplaceRange(length = 5, selectionStart = 1, selectionEnd = 4),
        )
    }

    @Test
    fun resolveEditableReplaceRangeClampsPartialAndOutOfBoundsIndices() {
        assertEquals(
            EditableReplaceRange(3, 3),
            resolveEditableReplaceRange(length = 5, selectionStart = -1, selectionEnd = 3),
        )
        assertEquals(
            EditableReplaceRange(3, 3),
            resolveEditableReplaceRange(length = 5, selectionStart = 3, selectionEnd = -1),
        )
        assertEquals(
            EditableReplaceRange(2, 4),
            resolveEditableReplaceRange(length = 4, selectionStart = 9, selectionEnd = 2),
        )
        assertEquals(
            EditableReplaceRange(0, 0),
            resolveEditableReplaceRange(length = -2, selectionStart = 3, selectionEnd = 1),
        )
    }

    @Test
    fun resolveCursorAfterReplaceTracksInsertedTextAndFilterTruncation() {
        assertEquals(
            6,
            resolveCursorAfterReplace(beforeLength = 5, afterLength = 8, range = EditableReplaceRange(3, 3)),
        )
        assertEquals(
            4,
            resolveCursorAfterReplace(beforeLength = 5, afterLength = 5, range = EditableReplaceRange(1, 4)),
        )
        assertEquals(
            6,
            resolveCursorAfterReplace(beforeLength = 5, afterLength = 6, range = EditableReplaceRange(5, 5)),
        )
        assertEquals(
            2,
            resolveCursorAfterReplace(beforeLength = 5, afterLength = 5, range = EditableReplaceRange(2, 2)),
        )
        assertEquals(
            6,
            resolveCursorAfterReplace(beforeLength = 2, afterLength = 6, range = EditableReplaceRange(0, 2)),
        )
        assertEquals(
            1,
            resolveCursorAfterReplace(beforeLength = 5, afterLength = 2, range = EditableReplaceRange(1, 4)),
        )
    }

    @Test
    fun mergeEditableChangeRangeTracksNestedInsertionsAndDeletions() {
        assertEquals(
            EditableReplaceRange(0, 4),
            mergeEditableChangeRange(current = null, start = 0, before = 0, count = 4),
        )
        assertEquals(
            null,
            mergeEditableChangeRange(current = null, start = 0, before = 2, count = 0),
        )
        assertEquals(
            EditableReplaceRange(0, 11),
            mergeEditableChangeRange(
                current = EditableReplaceRange(5, 9),
                start = 0,
                before = 0,
                count = 2,
            ),
        )
        assertEquals(
            EditableReplaceRange(2, 6),
            mergeEditableChangeRange(
                current = EditableReplaceRange(5, 9),
                start = 0,
                before = 3,
                count = 0,
            ),
        )
    }
}
