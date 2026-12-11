// ORIGIN: ours. The choice, the titles and the plain words here are the app maker's own, not a provider's.
// The Arabic wording is the phrase as the named hadith gives it: pasted by the owner, never typed or changed by an agent.
// Rules and the register: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md
package com.example.quran.core.dua.ours

/**
 * What only the file of ours must hold, row by row: the status, who supplied the wording, the date of the owner's check and the gate of a public build. Every failure names the row and says the way out,
 * because a row of ours that is half checked must never reach a reader (a provider's list has no such rules: nobody of ours reads it word by word).
 */
internal object OwnDuaRules {
    const val DRAFT = "draft"
    const val CHECKED = "checked"
    private const val OWNER = "owner"
    private val DATE_SHAPE = Regex("(\\d{4})-(\\d{2})-(\\d{2})")
    private val FINGERPRINT_SHAPE = Regex("[0-9a-f]{64}")

    /**
     * Checks one row and gives back whether it is a draft. A draft is a wording the owner pasted but has not read together with our lines; it is shown in a test build and refused in a public one:
     * the release step stops first (Code/Development/Duas/ours_check.py --release), and this stop is the second line, a hard one on purpose, because skipping the row quietly would hide a wording
     * the owner has not read. The wording is supplied by the owner and nobody else; the fingerprint, where there is one, is only checked for its shape here (ours_check.py compares it with the wording).
     */
    fun check(id: String, status: String, suppliedBy: String?, checkedOn: String?, fingerprint: String?, drafts: Drafts): Boolean {
        require(status == DRAFT || status == CHECKED) { "The short dua $id has the status \"$status\": it is \"$DRAFT\" or \"$CHECKED\"" }
        require(suppliedBy == OWNER) {
            "The wording of the short dua $id says it was supplied by ${suppliedBy?.let { "\"$it\"" } ?: "nobody"}: only the owner pastes wording, an agent never types it"
        }
        require(fingerprint == null || FINGERPRINT_SHAPE.matches(fingerprint)) { "The short dua $id has a fingerprint that is not 64 lower case hex digits" }
        if (status == DRAFT) {
            require(checkedOn == null) { "The short dua $id is a draft but carries the date of a check ($checkedOn): a row the owner checked is \"$CHECKED\", and a draft has no date" }
            require(drafts == Drafts.Allowed) {
                "The short dua $id is still a draft, and a public build holds only checked rows. The owner reads its wording and its lines, then marks it checked (ours_import.py --approve $id)"
            }
            return true
        }
        val date = requireNotNull(checkedOn) { "The short dua $id is checked but has no date of the owner's check (wording.checked_on, written 2026-11-06)" }
        val parts = requireNotNull(DATE_SHAPE.matchEntire(date)) { "The short dua $id has the date \"$date\" for the owner's check: write it as year, month and day, 2026-11-06" }
        require(parts.groupValues[2].toInt() in 1..12 && parts.groupValues[3].toInt() in 1..31) { "The short dua $id has the date \"$date\", which is not a day of a year" }
        return false
    }
}
