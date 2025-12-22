# FloatingHeadComposer

FloatingHeadComposer is a Windows desktop app that merges a screen recording with a floating head video.
Everything runs locally on your machine using FFmpeg.

**No servers. No uploads. Your files stay on your PC.**

## What the app does

Takes two videos

Screen recording

Camera or talking head video

Overlays the head video on the screen video

Exports a single MP4 file

Runs fully offline on Windows

## How it is built (Architecture)

**Language: Java**

**UI: JavaFX**

**Video processing: FFmpeg**

**Build tool: Maven**

Packaging: jpackage app image

**The app uses JavaFX for the interface and calls FFmpeg directly to perform video composition.
FFmpeg handles scaling, overlay, and audio selection.**

**There is no backend. No cloud services. No telemetry.**

## Core components

### MainApp
JavaFX application entry point.

### MainView
UI layout and user interactions.

### OverlaySettings
Stores overlay position, scale, margin, and audio settings.

### FfmpegRunner
Builds and executes FFmpeg commands.

### PathUtil
Locates ffmpeg.exe and ffprobe.exe at runtime.

# Why this approach

FFmpeg is reliable and fast for video processing.

JavaFX provides a native desktop UI.

jpackage bundles Java and JavaFX so users do not need Java installed.

Running locally avoids privacy and hosting issues.

## Requirements to build

**Windows 10 or newer**

**JDK 25**

**Maven 3.9+**

**FFmpeg**

**JavaFX SDK 25.0.1**

**JavaFX jmods 25.0.1**

_These versions are known to work together.
Do not mix Java and JavaFX versions unless you know what you are doing._

Install dependencies
Install JDK 25

## Run in PowerShell:

winget install --id EclipseAdoptium.Temurin.25.JDK -e


Close and reopen PowerShell.

Verify:

java -version
javac -version
jpackage --version

Install Maven

Run:

winget install --id Apache.Maven -e


Verify:

mvn -v

Install FFmpeg

Run:

winget install Gyan.FFmpeg


Verify:

ffmpeg -version
ffprobe -version

Install JavaFX

Download JavaFX SDK 25.0.1 for Windows from:

https://gluonhq.com/products/javafx/

Extract to:

E:\javafx-sdk-25.0.1


Download JavaFX jmods 25.0.1 from the same page and extract to:

E:\javafx-jmods-25.0.1

Build the project

From the project root:

mvn clean package


## This creates:

target\FloatingHeadComposer-0.1.0.jar

Run without packaging

Use this to confirm the app works before packaging.

java --module-path "E:\javafx-sdk-25.0.1\lib" --add-modules javafx.controls,javafx.graphics -jar target\FloatingHeadComposer-0.1.0.jar


The app window should open.

Build a Windows app image

This creates a portable Windows app folder with Java bundled.

Remove any existing output first:

Remove-Item -Recurse -Force ".\FloatingHeadComposer" -ErrorAction SilentlyContinue


Run jpackage:

jpackage --type app-image `
  --dest ".\dist" `
  --name FloatingHeadComposer `
  --app-version 0.1.0 `
  --input target `
  --main-jar FloatingHeadComposer-0.1.0.jar `
  --main-class app.MainApp `
  --module-path "E:\javafx-jmods-25.0.1" `
  --add-modules javafx.controls,javafx.graphics `
  --win-console


## The app will appear in:

dist\FloatingHeadComposer

How to run the app

If you are using the packaged app:

Open the app folder.

**Double click FloatingHeadComposer.exe.**

The app launches.

_If Windows SmartScreen appears, click More info, then Run anyway._

# How to use the app
### Step 1. Select videos

Choose a screen recording video.

Choose a head camera video.

MP4 with H.264 works best.

### Step 2. Adjust layout

Pick head position.

Adjust size.

Set margin.

Choose audio source.

### Step 3. Choose output folder

Select where the final video will be saved.

### Step 4. Export

Click Export.

Wait for processing to finish.

The merged MP4 appears in the output folder.

Supported formats

Recommended:

MP4

H.264 video

AAC audio

Other formats may work but are not guaranteed.

FFmpeg notes

If FFmpeg is not bundled with the app:

Install FFmpeg.

Ensure ffmpeg.exe and ffprobe.exe are on PATH.

Verify with:

ffmpeg -version
ffprobe -version

## Common issues
App runs as jar but fails when packaged

JavaFX jmods are missing or mismatched.
Use JavaFX jmods that match your JDK version.

Failed to launch JVM popup

JavaFX modules were not included correctly in the app image.

Export fails

Check that FFmpeg is available and input videos are valid.

Privacy

No uploads

No tracking

No analytics

All processing happens locally.

Roadmap

Planned features:

Preview frame before export

Circular head mask

Audio mixing

Presets for YouTube and TikTok

Export queue
