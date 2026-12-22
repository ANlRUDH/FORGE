package com.attan.forge.core.util

object CoachQuotes {
    fun forDay(dayNumber: Int, isBeforeStart: Boolean, elbowScore: Int?): String {
        if (isBeforeStart) {
            return "Tomorrow is Day 1! Watch the animations tonight so you don't stare at the cable machine pretending you're checking emails."
        }
        if (elbowScore != null && elbowScore <= 5) {
            return "Elbow check is $elbowScore/10. Tendons don't accept apologies — keep 2–3 RIR and let the ego take a nap today."
        }
        return when (dayNumber) {
            1 -> "Deadlift day. Brace like someone is about to poke your ribs. Leave ego at the shoe rack."
            2 -> "Push day! Smooth lower, strong press. Your pecs can't read the plate numbers — they only feel tension."
            3 -> "Leg day + forearms. Public service announcement: NO Stairmaster today. Your quads negotiated a ceasefire."
            4 -> "Arm Priority Pull! Biceps & Hammers go FIRST while fresh. Walk in calm, leave accidentally brushing doorways."
            5 -> "Arm Priority Push! Heavy press then long-head tricep extension. Check your shins before jogging — mercy is legal."
            6 -> "Hypertrophy Legs + Forearm Torque. Slow Reverse EZ curls — swinging is just interpretive dance with iron."
            7 -> "Rest day = sneaky growth day. Muscles break at the gym and actually upgrade while you eat protein and sleep."
            else -> "Show up, log the reps, let compounding do its loud thing quietly."
        }
    }

    val restTips = listOf(
        "Drop your shoulders, inhale 4s nose, exhale 6s mouth. Heart rate down = stronger next set.",
        "Sip water. Being even mildly dehydrated quietly taxes strength like an unpaid fine.",
        "Picture rep #1 before grabbing the bar: tight core, calm path, zero panic.",
        "Weeks 1–4? Stopping 1–2 reps shy of grinding beats ugly form every single time.",
        "Log honestly — nobody hands out gold medals for fake reps in a private tracker.",
        "Forearm rule: slow lowering, zero jerking, 2 RIR while your elbow tendons level up.",
        "Shake out your hands gently so your grip wakes back up before pulling.",
        "Rest timer check: put the doom-scroll away 10 seconds early and get set.",
        "Fun fact: checking Instagram between sets officially doubles your rest time.",
    )

    val completionLines = listOf(
        "Boom! Another brick locked into the foundation. Go eat something with actual protein.",
        "Day-one beginners promise. You actually showed up and logged every rep.",
        "Iron conquered. Your couch is filing a missing-person report.",
        "Stronger than yesterday — even if your legs temporarily disagree on stairs.",
        "Session saved cleanly! Now hydrate, smash your protein target, and sleep like royalty.",
    )

    val morningWeightReminders = listOf(
        "Your weighing scale is feeling ignored. Step on it before it writes a sad poem.",
        "Morning mission (2 min): bathroom, scale, sleep hours. Zero cardio required.",
        "Fast-check! Log morning weight before chai/breakfast steals the plot twist.",
    )

    val workoutReminders = listOf(
        "The barbells are gossiping about whether you're showing up today. Prove 'em wrong.",
        "Gym check! Even a 'Partial' beats negotiating with the bed for another hour.",
        "Reminder: muscles don't grow from watching workout animations under a blanket.",
    )

    val eveningMacroReminders = listOf(
        "Protein check! Chicken breasts and paneer everywhere are silently judging you.",
        "Evening 3-min log: calories, protein, steps, elbow score. Close the loop like a pro!",
        "Did you eat like an athlete or like an exam-week goblin? Log it honestly!",
    )

    val photoReminders = listOf(
        "Every 3 days = photo check-in! Flexing in the bathroom mirror doesn't auto-save.",
        "Baseline/check-in photo due! Same light, no wrist wraps, honest angles.",
    )

    val measureReminders = listOf(
        "Wednesday tape day! Cold & unpumped — no emergency bicep curls before measuring.",
        "Measure waist, arms R/L & forearms R/L. Science beats guessing every single week!",
    )
}
