# CHESS-BOSS

Android chess and learning application built with Kotlin and Jetpack Compose.

## Current foundation
- Native Android project structure
- Jetpack Compose entry point and dark visual theme
- Persian/English home-screen language toggle
- Initial chessboard layout
- Offline-first direction; no account or network dependency

## Planned implementation sequence
1. Chess domain model and complete legal move validation
2. Local two-player game flow, clocks, undo and game state
3. Offline AI with three difficulty levels
4. Lessons, puzzles and progress tracking
5. Local Wi-Fi multiplayer
6. Optional online services

## Build
Open this repository in Android Studio, use JDK 17, install Android SDK 35, and sync Gradle.
The Gradle wrapper is not included in this initial bootstrap; Android Studio can use its configured Gradle installation.
