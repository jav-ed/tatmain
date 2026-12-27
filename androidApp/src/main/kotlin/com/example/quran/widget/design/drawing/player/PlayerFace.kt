package com.example.quran.widget.design.drawing.player

import android.graphics.Bitmap
import android.graphics.Paint
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.widget.appearance.Treatment
import com.example.quran.widget.design.drawing.Page
import com.example.quran.widget.player.Control
import com.example.quran.widget.player.PlayerCard
import kotlin.math.min

internal class PlayerFace(private val page: Page, private val card: PlayerCard, private val portrait: Bitmap) {
    private val controls = Transport(page, card)
    private val name = card.surah.transliteratedName
    private val reciter = card.voiceName

    fun draw(): List<Control> = with(page) {
        playerGround()
        when {
            h < 115f -> strip()
            w < 260f -> square()
            look.treatment == Treatment.Halo -> halo()
            look.treatment == Treatment.Folio -> folio()
            else -> city()
        }
        controls.controls
    }

    private fun strip() = with(page) {
        val halo = look.treatment == Treatment.Halo
        val folio = look.treatment == Treatment.Folio
        val middle = h/2
        // A Samsung four-cell strip is only 320 dp wide on a five-column launcher.
        val measure = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = type.sans; textSize = 11.5f }
        val hasRoom = measure.measureText(reciter) <= w - 215f
        val skip = halo && w >= 306 && scale < 1.4f && hasRoom && (card.previous || card.next)
        val side = min(if (skip) 21f else 25f,h*.31f)
        val button = min(if (skip) 22.5f else 24f,h*.325f)
        val showFace = w >= 213f
        // The ring of Halo stands further out than the picture.
        val start = if (showFace) side*2 + (if (halo) 30 else 24) else 13f
        val x = w - if (skip) 76f else min(48f,button+17)
        val end = when {
            folio && w >= 315 -> w*.60f
            skip -> x-74
            else -> x-button-13
        }
        val room = end-start
        if (showFace) {
            portrait(portrait,side+14,middle,side)
            if (halo) controls.ring(side+14,middle,side+4)
        }
        if (!halo) controls.ring(x,middle,button+5)
        val ayah = if (card.following) SharedPlacesText.ayah(card.ref.ayah) else card.position
        val status = card.status
        if (showFace && h >= 83f && room < 142f) {
            word(name, start, h*.256f, 22f, room, ink, voice)
            word(reciter, start, h*.514f, 14f, room, quiet)
            word(card.position, start, h*.75f, 13f, room, gold)
            controls.play(x,middle,button,if (skip) 49f else null)
            return@with
        }
        val showAyah = status == null && showFace && room > 106f
        val annotation = min(room*.425f, measure.measureText(ayah)*1.24f)
        val titleRoom = if (showAyah) room-annotation-7 else room
        val used = word(name,start,h*.33f,min(26f,h*.37f),titleRoom,ink,voice)
        if (showAyah) word(ayah,start+used+9,h*.34f,min(14f,h*.215f),room-used-9,gold)
        val detail = status ?: if (showFace) reciter else ayah
        word(detail,start,h*.687f,min(16f,h*.242f),room,quiet)
        controls.play(x,middle,button,if (skip) 49f else null)
    }

    private fun square() = with(page) {
        if (look.treatment == Treatment.Halo) {
            val position = card.status ?: if (card.following) SharedPlacesText.ayah(card.ref.ayah) else card.position
            val detailed = h >= 163f
            val r = min(w*.169f,h*(if (detailed) .135f else .143f))
            val y = h*(if (detailed) .203f else .226f)
            portrait(portrait,w/2,y,r)
            controls.ring(w/2,y,r+5)
            center(name,h*(if (detailed) .456f else .51f),min(28f,h*.132f),w-22)
            if (detailed) center(reciter,h*.577f,min(15f,h*.076f),w-20,quiet,type.sans)
            center(position,h*(if (detailed) .68f else .645f),min(14f,h*.073f),w-24,gold,type.sans)
            val gap = if (w >= 150 && h >= 154) min(54f,w*.321f) else null
            controls.play(w/2,min(h*.854f,h-24f),min(23f,h*.109f),gap)
        } else {
            portrait(portrait,w*.205f,h*.196f,min(24f,h*.116f))
            word(name,15f,h*.449f,min(35f,h*.17f),w-30,ink,voice)
            word(reciter,16f,h*.586f,min(16f,h*.09f),w-30,quiet)
            val x = w-min(45f,w*.25f)
            val y = min(h*.80f,h-24f)
            val radius = min(24f,h*.121f)
            word(card.status ?: if (card.following) SharedPlacesText.ayah(card.ref.ayah) else card.position,
                15f,y,min(17f,h*.105f),x-radius-25,gold)
            controls.ring(x,y,radius+5)
            controls.play(x,y,radius)
        }
    }

    private fun halo() = with(page) {
        val x = w*.226f
        val y = h*.434f
        val radius = min(w*.123f,h*.24f)
        val right = w*.691f
        val room = w*.532f
        portrait(portrait,x,y,radius)
        controls.ring(x,y,radius*1.12f,marks=true)
        word(card.position,x,h*.873f,min(16f,h*.078f),w*.395f,gold,type.sans,Paint.Align.CENTER)
        word(name,right,h*.255f,min(49f,h*.215f),room,ink,voice,Paint.Align.CENTER)
        word(reciter,right,h*.432f,min(19f,h*.088f),room,quiet,type.sans,Paint.Align.CENTER)
        controls.play(right,h*.724f,min(31f,h*.142f),if (w >= 275) (w*.157f).coerceIn(49f,72f) else null)
    }

    private fun city() = with(page) {
        val r = min(24f,h*.108f)
        val left = w*.057f
        val button = min(29f,h*.133f)
        // The corner under the green dome: the button never covers it.
        val x = w-left-button-4
        val y = h*.79f
        portrait(portrait,left+r,h*.199f,r)
        word(reciter,left+2*r+10,h*.201f,min(19f,h*.087f),w*.62f-left-2*r-10,ink)
        word(name,left,h*.473f,min(60f,h*.253f),w*.54f,ink,voice)
        word(card.position,left,h*.7f,min(18f,h*.092f),w*.58f,gold)
        if (card.action != null) {
            dot(x,y,button+7,gold)
            dot(x,y,button+6,inks.ground)
        }
        controls.play(x,y,button)
        controls.lineOfProgress(left,if (card.action != null) x-button-24 else w-left,h*.864f)
    }

    private fun folio() = with(page) {
        val x = w*.146f
        val radius = min(w*.06f,h*.111f)
        bookmark(x,radius*2.52f,h*.42f)
        portrait(portrait,x,h*.21f,radius)
        word(name,w*.26f,h*.171f,min(40f,h*.177f),w*.40f,ink,voice)
        word(reciter,w*.26f,h*.325f,min(17f,h*.084f),w*.402f,quiet)
        val left = w*.06f
        val length = word(card.position,left,h*.558f,min(17f,h*.078f),w*.46f,gold)
        controls.lineOfProgress(left+length+16,w-left,h*.558f)
        controls.play(w/2,h*.795f,min(28f,h*.131f),min(76f,w*.20f))
    }
}
