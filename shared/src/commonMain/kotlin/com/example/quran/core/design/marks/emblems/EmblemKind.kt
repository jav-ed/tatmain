package com.example.quran.core.design.marks.emblems

import com.example.quran.core.design.marks.drawings.horizon
import com.example.quran.core.design.marks.drawings.lantern
import com.example.quran.core.design.marks.drawings.openHands
import com.example.quran.core.design.marks.drawings.rain
import com.example.quran.core.design.marks.Mark
import com.example.quran.core.design.marks.MarkKind
import com.example.quran.core.design.marks.markOf

/**
 * The nine emblems that tell the topics of a collection apart at a glance, first those of the duas (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md has the idea behind each). Five are marks the
 * app already has and four are new. They are a family of their own and not part of [MarkKind]: that enum gives a reciter a mark by the place in a list (`place % entries.size`), so a longer one
 * would change the mark of every reciter. The rules are those of the marks: nothing that is a building or a face, no star, one idea each.
 */
enum class EmblemKind { OpenHands, OliveBranch, Moon, Honeycomb, Rain, Lantern, DatePalm, EarOfGrain, Horizon }

/** The mark of an emblem, made new each time: a part that is drawn on is measured when it is first drawn, so a caller keeps the mark it made for as long as it shows it. */
fun emblemMark(kind: EmblemKind): Mark = when (kind) {
    EmblemKind.OpenHands -> openHands()
    EmblemKind.OliveBranch -> markOf(MarkKind.OliveBranch)
    EmblemKind.Moon -> markOf(MarkKind.Moon)
    EmblemKind.Honeycomb -> markOf(MarkKind.Honeycomb)
    EmblemKind.Rain -> rain()
    EmblemKind.Lantern -> lantern()
    EmblemKind.DatePalm -> markOf(MarkKind.DatePalm)
    EmblemKind.EarOfGrain -> markOf(MarkKind.EarOfGrain)
    EmblemKind.Horizon -> horizon()
}
