package com.brixis.app.core.di

import android.content.Context
import com.brixis.app.feature.game.domain.GameEngine

/**
 * Root manual dependency injection contract for Brixis.
 *
 * Core infrastructure and feature dependencies will be wired lazily here across Phases 1-4:
 * - core/database: Room database & Match History DAO
 * - core/datastore: Preferences DataStore (settings, high score, active palette, auto-save snapshot)
 * - core/audio: Low-latency SoundPool & haptic feedback controllers
 * - feature/game, feature/history, feature/settings: Repositories and domain use-cases
 */
interface AppContainer {
    val applicationContext: Context
    val gameEngine: GameEngine
}

class DefaultAppContainer(context: Context) : AppContainer {
    override val applicationContext: Context = context.applicationContext

    override val gameEngine: GameEngine by lazy { GameEngine() }

    // Phase 2-4: Wire lazy singletons for core/{database, datastore, audio}
    // and feature/{game, history, settings} repositories/use-cases here.
}
