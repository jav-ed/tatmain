# Blender animation on Android

**2026-12-14.** Choose the export by what the person can change. Blender creates the art. The Android player and Kotlin code determine which interactions remain possible at runtime.

## The journal on the Galaxy S24+

[book.py](../../../../../Code/Development/Design/MotionLab/art/book.py) builds an unlettered journal in Blender 5.2.1 with separate rigid geometry for the body and cover. The six-second `Open` action rotates the cover about the binding. The [Android viewer](../../../../../Code/Development/Design/MotionLab/src/main/kotlin/Journal.kt) uses Filament 1.81.2 to sample the action at the chosen time. A horizontal drag changes the camera angle independently.

The closed and open poses, camera rotation, pause and reset worked on the phone. Set the Principled BSDF inputs directly. Viewport colors alone exported six identical gray materials. Check each exported base color and inspect the cover, inlay, paper and ribbon at several angles. Allow space for the raised cover partway through the action.

This validates rigid motion. It leaves skeletal deformation, textures and cloth untested. See the [phone setup](motion_Lab.md), [package and performance measurements](performance.md) and the separate [cloth study](../../../Prayer_Figure/cloth_And_Animation.md).

## Other export choices

- **A fixed sequence.** Render in Blender and play a local video with [Media3 on Android](https://developer.android.com/media/media3/exoplayer/hello-world). This keeps the appearance of simulated cloth and lighting. Playback controls can change the time, but the camera and lighting are fixed.
- **A movable object.** Export a [binary glTF file](https://docs.blender.org/manual/en/latest/addons/scene_gltf2.html) with named clips. Object transforms, bone animation and shape keys travel well. A live Blender cloth simulation needs conversion or a pre-render. Map gesture progress to clip time in Kotlin with [Filament's Android Animator](https://github.com/google/filament/blob/main/android/gltfio-android/src/main/java/com/google/android/filament/gltfio/Animator.java). The app owns the interaction and needs a renderer integration on each platform.
- **A whole scene with live physics.** [Godot embeds in Android](https://docs.godotengine.org/en/stable/tutorials/platform/android/android_library.html). Its extra engine and lifecycle are hard to justify for a single control. A local Blender 5.2.1 to Godot 4.7.2 check confirmed that a rigid hinge clip can be sampled forwards and backwards at arbitrary times. That desktop check used a simple hinge. The phone ran Filament.
