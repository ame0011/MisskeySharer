package com.amesingularity.misskeysharer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

/**
 * Material Design 3 Expressive 風モーションの定数とヘルパー。
 *
 * コンポーネントレベルのモーションは [MaterialTheme.motionScheme]
 * （[AppTheme] で [androidx.compose.material3.MotionScheme.expressive] を設定済み）を参照する。
 * ここには MotionScheme の対象外である画面遷移や entrance アニメーション用リソースを定義する。
 */
internal object Motion {

    /**
     * 画面遷移用イージング（M3 の emphasized イージング）。
     *
     * 画面遷移では [MaterialTheme.motionScheme] のスプリング spec ではなく
     * tween + 三次ベジェを意図的に使う。スプリングは終値をオーバーシュートするため、
     * 遷移中に画面端ですき間（Window 背景の露出）が生じる可能性があるため。
     *
     * - [EMPHASIZED_DECELERATE_EASING]: 入る画面用（序盤速く、終盤減速）
     * - [EMPHASIZED_ACCELERATE_EASING]: 出る画面用（序盤遅く、終盤加速）
     *
     * 入る側の進捗が常に出る側より先行するため、両画面は重なり、
     * 遷移中 すき間（背景色が覗く状態）が生じない。
     */
    val EMPHASIZED_DECELERATE_EASING = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EMPHASIZED_ACCELERATE_EASING = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    /** 画面遷移の時間（ms） */
    const val SCREEN_TRANSITION_DURATION_MS = 350

    /** entrance アニメーションの下からスライド距離（dp） */
    const val ENTRANCE_SLIDE_DP = 16

    /** スタガー entrance アニメーションの項目間の遅延（ms） */
    const val STAGGER_DELAY_MS = 60
}

/**
 * 下からスライドアップしながらフェードインする entrance アニメーションの進捗（0f → 1f）。
 *
 * [delayMillis] 分開始を遅延する（複数の項目をスタガー表示するため）。
 * 値は [MaterialTheme.motionScheme] の effects spec でアニメーションされる。
 */
@Composable
internal fun rememberEntranceAnimatable(delayMillis: Int = 0): Animatable<Float, AnimationVector1D> {
    // MaterialTheme.motionScheme は @Composable コンテキストでのみ読み取れるため、ローカル値に保持する
    val motionScheme = MaterialTheme.motionScheme
    val animatable = remember { Animatable(0f) }
    LaunchedEffect(animatable, delayMillis) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        animatable.animateTo(
            targetValue = 1f,
            animationSpec = motionScheme.defaultEffectsSpec()
        )
    }
    return animatable
}