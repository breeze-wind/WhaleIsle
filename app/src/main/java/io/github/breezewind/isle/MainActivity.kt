package io.github.breezewind.isle

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.graphics.Rect
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*

class MainActivity: ComponentActivity(){
    private val vm:CabinModel by viewModels()
    private var mini by mutableStateOf(false)
    private var stageVisible by mutableStateOf(false)
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        mini=isInPictureInPictureMode
        setContent { Cabin(vm,mini,stageVisible,::pin) }
    }
    private fun pin() {
        val entered=runCatching {
            val root=window.decorView
            val width=minOf(root.width,(root.height*.8f).toInt())
            val height=width*5/4
            val left=if(root.width > root.height) 0 else (root.width-width)/2
            val top=((root.height-height)*.33f).toInt()
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(4,5))
                .setSourceRectHint(Rect(left,top,left+width,top+height))
            // Enter only from the explicit button. Home should always let the user leave.
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
                enterPictureInPictureMode(params.build())
        }.getOrDefault(false)
        if(!entered) Toast.makeText(this,"这台设备未开放画中画，可以在系统应用设置里查看。",Toast.LENGTH_LONG).show()
    }
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode:Boolean,newConfig:Configuration){
        super.onPictureInPictureModeChanged(isInPictureInPictureMode,newConfig)
        mini=isInPictureInPictureMode
    }
    override fun onStart(){ super.onStart();stageVisible=true }
    override fun onPause(){ vm.persist();super.onPause() }
    override fun onStop(){stageVisible=false;super.onStop()}
}
