package com.gasodoapp.gasodo.feature.onboarding

/**
 * Stages of the onboarding flow, in the order the pager shows them.
 *
 * The declaration order is the page order, so adding a stage only means appending an entry here and
 * a branch in the screen.
 */
enum class OnboardingStep {
    START,
    UNITS,
    CAR,
}

