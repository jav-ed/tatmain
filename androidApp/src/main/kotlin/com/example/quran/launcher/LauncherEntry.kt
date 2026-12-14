package com.example.quran.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.quran.MainActivity

// The media notification must outlive a change of launcher alias. Links and notices also target MainActivity directly.
fun openTatmain(context: Context): Intent =
    Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** The aliases are public. Forward only a normal launch, never external extras or a route supplied to an alias. */
class LauncherEntry : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(openTatmain(this))
        finish()
    }
}
