package com.valmaim.app.data

import org.json.JSONArray
import org.json.JSONObject

fun AimSettings.toJson(): JSONObject = JSONObject().apply {
    put("strength", strength.toDouble())
    put("settleDistance", settleDistance.toDouble())
    put("smoothing", smoothing.toDouble())
    put("maxStep", maxStep.toDouble())
    put("reach", reach.toDouble())
    put("headOffset", headOffset.toDouble())
    put("verticalOnly", verticalOnly)
    put("holdToArm", holdToArm)
    put("armDelay", armDelay)
    put("panicLongPress", panicLongPress)
    put("autoArmOnRound", autoArmOnRound)
    put("lockStickiness", lockStickiness)
    put("preferNearest", preferNearest)
    put("preferClosest", preferClosest)
    put("ignoreCovered", ignoreCovered)
    put("minConfidence", minConfidence.toDouble())
    put("prediction", prediction)
    put("wobble", wobble.toDouble())
    put("microJitter", microJitter)
    put("reactionDelay", reactionDelay)
    put("fireWhenSettled", fireWhenSettled)
    put("fireHold", fireHold)
    put("recoilPull", recoilPull)
    put("burstLimit", burstLimit)
    put("captureRate", captureRate)
    put("captureWidth", captureWidth)
    put("frameSkip", frameSkip)
    put("thermalGuard", thermalGuard)
    put("detectionLayer", detectionLayer.name)
    put("modelName", modelName)
    put("bubbleX", bubbleX)
    put("bubbleY", bubbleY)
    put("gearX", gearX)
    put("gearY", gearY)
    put("bubbleOpacity", bubbleOpacity.toDouble())
    put("ghostDuringFire", ghostDuringFire)
    put("drawBoxes", drawBoxes)
    put("drawReachRing", drawReachRing)
    put("boxColor", boxColor)
    put("recordClips", recordClips)
    put("clipLength", clipLength)
    put("bufferMb", bufferMb)
    put("flagForTraining", flagForTraining)
    put("replaySpeed", replaySpeed.toDouble())
    put("purgeAfterAccept", purgeAfterAccept)

    val arr = JSONArray()
    profiles.forEach { p ->
        arr.put(JSONObject().put("name", p.name).put("scopeMultiplier", p.scopeMultiplier.toDouble()))
    }
    put("profiles", arr)
    put("activeProfile", activeProfile)
    put("scopeMultiplier", scopeMultiplier.toDouble())
    put("autoSwitchOnPickup", autoSwitchOnPickup)
    put("showLatency", showLatency)
    put("dropAlarm", dropAlarm)
    put("logLevel", logLevel.name)
    put("preset", preset.name)
}

fun aimSettingsFromJson(o: JSONObject): AimSettings {
    val d = AimSettings()
    val profiles = mutableListOf<WeaponProfile>()
    o.optJSONArray("profiles")?.let { arr ->
        for (i in 0 until arr.length()) {
            val po = arr.optJSONObject(i) ?: continue
            profiles += WeaponProfile(
                po.optString("name", "Weapon"),
                po.optDouble("scopeMultiplier", 0.45).toFloat()
            )
        }
    }
    return AimSettings(
        strength = o.optDouble("strength", d.strength.toDouble()).toFloat(),
        settleDistance = o.optDouble("settleDistance", d.settleDistance.toDouble()).toFloat(),
        smoothing = o.optDouble("smoothing", d.smoothing.toDouble()).toFloat(),
        maxStep = o.optDouble("maxStep", d.maxStep.toDouble()).toFloat(),
        reach = o.optDouble("reach", d.reach.toDouble()).toFloat(),
        headOffset = o.optDouble("headOffset", d.headOffset.toDouble()).toFloat(),
        verticalOnly = o.optBoolean("verticalOnly", d.verticalOnly),
        holdToArm = o.optBoolean("holdToArm", d.holdToArm),
        armDelay = o.optInt("armDelay", d.armDelay),
        panicLongPress = o.optBoolean("panicLongPress", d.panicLongPress),
        autoArmOnRound = o.optBoolean("autoArmOnRound", d.autoArmOnRound),
        lockStickiness = o.optInt("lockStickiness", d.lockStickiness),
        preferNearest = o.optBoolean("preferNearest", d.preferNearest),
        preferClosest = o.optBoolean("preferClosest", d.preferClosest),
        ignoreCovered = o.optBoolean("ignoreCovered", d.ignoreCovered),
        minConfidence = o.optDouble("minConfidence", d.minConfidence.toDouble()).toFloat(),
        prediction = o.optInt("prediction", d.prediction),
        wobble = o.optDouble("wobble", d.wobble.toDouble()).toFloat(),
        microJitter = o.optBoolean("microJitter", d.microJitter),
        reactionDelay = o.optInt("reactionDelay", d.reactionDelay),
        fireWhenSettled = o.optBoolean("fireWhenSettled", d.fireWhenSettled),
        fireHold = o.optInt("fireHold", d.fireHold),
        recoilPull = o.optInt("recoilPull", d.recoilPull),
        burstLimit = o.optInt("burstLimit", d.burstLimit),
        captureRate = o.optInt("captureRate", d.captureRate),
        captureWidth = o.optInt("captureWidth", d.captureWidth),
        frameSkip = o.optInt("frameSkip", d.frameSkip),
        thermalGuard = o.optBoolean("thermalGuard", d.thermalGuard),
        detectionLayer = runCatching {
            DetectionLayer.valueOf(o.optString("detectionLayer", d.detectionLayer.name))
        }.getOrDefault(d.detectionLayer),
        modelName = o.optString("modelName", d.modelName),
        bubbleX = o.optInt("bubbleX", d.bubbleX),
        bubbleY = o.optInt("bubbleY", d.bubbleY),
        gearX = o.optInt("gearX", d.gearX),
        gearY = o.optInt("gearY", d.gearY),
        bubbleOpacity = o.optDouble("bubbleOpacity", d.bubbleOpacity.toDouble()).toFloat(),
        ghostDuringFire = o.optBoolean("ghostDuringFire", d.ghostDuringFire),
        drawBoxes = o.optBoolean("drawBoxes", d.drawBoxes),
        drawReachRing = o.optBoolean("drawReachRing", d.drawReachRing),
        boxColor = o.optInt("boxColor", d.boxColor),
        recordClips = o.optBoolean("recordClips", d.recordClips),
        clipLength = o.optInt("clipLength", d.clipLength),
        bufferMb = o.optInt("bufferMb", d.bufferMb),
        flagForTraining = o.optBoolean("flagForTraining", d.flagForTraining),
        replaySpeed = o.optDouble("replaySpeed", d.replaySpeed.toDouble()).toFloat(),
        purgeAfterAccept = o.optBoolean("purgeAfterAccept", d.purgeAfterAccept),
        profiles = if (profiles.isEmpty()) d.profiles else profiles,
        activeProfile = o.optInt("activeProfile", d.activeProfile),
        scopeMultiplier = o.optDouble("scopeMultiplier", d.scopeMultiplier.toDouble()).toFloat(),
        autoSwitchOnPickup = o.optBoolean("autoSwitchOnPickup", d.autoSwitchOnPickup),
        showLatency = o.optBoolean("showLatency", d.showLatency),
        dropAlarm = o.optBoolean("dropAlarm", d.dropAlarm),
        logLevel = runCatching {
            LogLevel.valueOf(o.optString("logLevel", d.logLevel.name))
        }.getOrDefault(d.logLevel),
        preset = runCatching {
            Preset.valueOf(o.optString("preset", d.preset.name))
        }.getOrDefault(d.preset)
    )
}
