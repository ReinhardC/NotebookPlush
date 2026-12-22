package com.notebookplush.model

/**
 * Where to mark [places] beside a scrollbar. The places are in pixels from the top of the text's
 * scrolling area, in order; the marks from the top of the view, which is [view] high. With the
 * middle of the scrollbar's [handle] at a mark, its place is in the middle of the view. All marks
 * stay between [top] and [bottom], and one that is less than [gap] from the last is left out.
 */
fun scrollbarMarks(places: Sequence<Float>, view: Int, scrollMax: Int, handle: Float,
    top: Float, bottom: Float, gap: Float): List<Float> {
    if (scrollMax <= 0 || bottom < top) return emptyList()
    val marks = ArrayList<Float>()
    for (place in places) {
        val scroll = place - view / 2f
        val mark = (scroll * (view - handle) / scrollMax + handle / 2).coerceIn(top, bottom)
        if (marks.isEmpty() || mark - marks.last() >= gap) marks += mark
    }
    return marks
}
